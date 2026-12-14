package io.github.JamongFriend.HayaAi.calendar.domain.recurrence;

import io.github.JamongFriend.HayaAi.calendar.domain.common.ColorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * [반복 규칙] "매주 금요일 알바" 같은 규칙. 달력에 보이는 것은 규칙이 아니라, 규칙으로 만든 실제 항목(CalendarEntry)이다.
 *
 * 왜 항목을 실제로 만드나: 완료·순서·편집·알림이 모두 항목 단위라, 만들어 두면 보통 항목과 똑같이 다룰 수 있다.
 * 왜 규칙도 저장하나: "무제한" 반복은 항목을 끝까지 만들어 둘 수 없다. 필요한 날짜까지만 만들고 이어서 더 만든다.
 *
 * generatedUntil = 여기까지는 이미 만들었다는 표시. 이 날까지는 다시 만들지 않는다
 * → 사용자가 하루만 지운 항목이 되살아나지 않는다.
 */
@Entity
public class Recurrence {

    /** "횟수" 로 끝낼 때의 최댓값 */
    public static final int MAX_COUNT = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecurrenceFrequency frequency;

    @Column(nullable = false)
    private LocalDate anchorDate;       // 날짜 계산의 기준일 (요일, 며칠인지)

    private LocalDate lastDate;         // 마지막으로 반복할 수 있는 날, 무제한이면 null

    @Column(nullable = false)
    private LocalDate generatedUntil;

    @Column(nullable = false)
    private String content;             // 앞으로 만들 항목의 내용

    @Column(length = 7)
    private String color;

    protected Recurrence() {
    }

    /**
     * 첫 항목은 이미 달력에 있다 (반복을 건 그 항목). 그래서 첫날까지는 만든 것으로 본다.
     *
     * @param first 반복을 건 항목의 날짜
     */
    public Recurrence(LocalDate first, RecurrenceFrequency frequency, RecurrenceEnd end, String content, String color) {
        restart(first, requireFrequency(frequency));
        this.lastDate = lastDateOf(first, end);
        changeTemplate(content, color);
    }

    /** 앞으로 만들 항목의 내용과 글자색 */
    public void changeTemplate(String content, String color) {
        this.content = content;
        this.color = ColorCode.normalize(color);
    }

    /**
     * from 이후의 반복 방식을 바꾼다.
     *
     * 주기가 그대로면 기준일을 지킨다 → 매월 31일 반복을 2/28 항목에서 고쳐도 3월은 여전히 31일이다.
     *
     * @return 날짜를 처음부터 다시 잡았으면 true (from 뒤에 만들어 둔 항목의 날짜가 더는 맞지 않는다)
     */
    public boolean reschedule(LocalDate from, RecurrenceFrequency frequency, RecurrenceEnd end) {
        boolean restarted = requireFrequency(frequency) != this.frequency || from.isBefore(anchorDate);
        if (restarted) {
            restart(from, frequency);
        }
        this.lastDate = lastDateOf(from, end);
        forgetGeneratedAfterLastDate();
        return restarted;
    }

    /** date 부터는 반복하지 않는다 */
    public void endBefore(LocalDate date) {
        this.lastDate = date.minusDays(1);
        forgetGeneratedAfterLastDate();
    }

    /**
     * through 까지 새로 만들어야 할 날짜를 돌려주고, 거기까지 만든 것으로 표시한다.
     * 같은 날까지 다시 부르면 빈 목록이다.
     */
    public List<LocalDate> takeDatesThrough(LocalDate through) {
        LocalDate end = lastDate != null && lastDate.isBefore(through) ? lastDate : through;
        List<LocalDate> dates = new ArrayList<>();
        if (!end.isAfter(generatedUntil)) {
            return dates;
        }
        for (int n = firstIndexFrom(generatedUntil.plusDays(1)); ; n++) {
            LocalDate date = frequency.dateAt(anchorDate, n);
            if (date.isAfter(end)) {
                break;
            }
            dates.add(date);
        }
        generatedUntil = end;
        return dates;
    }

    /** date 이후(당일 포함)에서 아직 만들지 않은 첫 날짜. 마지막 날짜(lastDate)는 따지지 않는다 */
    public LocalDate nextDateToGenerate(LocalDate date) {
        LocalDate ungenerated = generatedUntil.plusDays(1);
        return frequency.dateAt(anchorDate, firstIndexFrom(date.isAfter(ungenerated) ? date : ungenerated));
    }

    private void restart(LocalDate first, RecurrenceFrequency frequency) {
        this.frequency = frequency;
        this.anchorDate = first;
        this.generatedUntil = first;
    }

    /** 끝나는 날을 앞당기면 그 뒤 항목은 지워진다. 나중에 다시 늘렸을 때 이어서 만들 수 있게 표시도 되돌린다 */
    private void forgetGeneratedAfterLastDate() {
        if (lastDate != null && lastDate.isBefore(generatedUntil)) {
            generatedUntil = lastDate;
        }
    }

    /** "5번" 은 from 을 1번째로 세어 마지막 날짜로 바꿔 둔다 → 이후 계산은 날짜 비교 하나로 끝난다 */
    private LocalDate lastDateOf(LocalDate from, RecurrenceEnd end) {
        if (end.count() != null) {
            return frequency.dateAt(anchorDate, firstIndexFrom(from) + end.count() - 1);
        }
        if (end.until() != null && end.until().isBefore(from)) {
            throw new IllegalArgumentException("반복 종료일(" + end.until() + ")이 시작일(" + from + ")보다 빠릅니다");
        }
        return end.until();
    }

    /** date 이후(당일 포함) 첫 회차 번호 */
    private int firstIndexFrom(LocalDate date) {
        int n = 0;
        while (frequency.dateAt(anchorDate, n).isBefore(date)) {
            n++;
        }
        return n;
    }

    private static RecurrenceFrequency requireFrequency(RecurrenceFrequency frequency) {
        if (frequency == null) {
            throw new IllegalArgumentException("반복 주기는 필수입니다");
        }
        return frequency;
    }

    public Long getId() { return id; }
    public RecurrenceFrequency getFrequency() { return frequency; }
    public LocalDate getAnchorDate() { return anchorDate; }
    public LocalDate getLastDate() { return lastDate; }
    public LocalDate getGeneratedUntil() { return generatedUntil; }
    public String getContent() { return content; }
    public String getColor() { return color; }
}
