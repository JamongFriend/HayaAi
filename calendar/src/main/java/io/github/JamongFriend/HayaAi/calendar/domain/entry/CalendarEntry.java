package io.github.JamongFriend.HayaAi.calendar.domain.entry;

import io.github.JamongFriend.HayaAi.calendar.domain.common.ColorCode;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * [캘린더 항목] 달력의 날짜 칸에 적는 한 줄. (예: "팀 회의 (15:00)", "이력서 수정")
 *
 * "할 일"과 "일정"을 나누지 않고 하나로 다룬다
 * - 날짜는 필수, 시각은 선택
 *   - 시각 없음 → 그날 해야 할 일 (예: 이력서 수정)
 *   - 시각 있음 → 정해진 시각의 일정 (예: 알바 (17:30 - 20:30))
 * - 둘 다 체크로 완료 처리할 수 있다
 * - 기존 아이(assistant)의 Todo 를 이 항목으로 통합했다. 아이는 calendar 모듈의 서비스를 통해 읽고 쓴다.
 *
 * 시각은 따로 입력받지 않고 내용(content)에 괄호로 적은 것을 읽는다 (EntryTime).
 * - 원본은 content 하나. time/endTime 은 content 가 바뀔 때마다 다시 계산되는 파생 값이라 직접 바꾸는 메서드가 없다
 *   → 두 값이 어긋날 수 없다 (내용엔 15:00 인데 time 은 14:00 같은 상태가 생기지 않음)
 * - 파생 값인데도 컬럼으로 저장하는 이유: 알림/브리핑이 "오늘 15시 일정"을 DB 에서 바로 찾을 수 있게
 *
 * 순서(position)는 사용자가 적은 줄 순서다. 시각순으로 자동 정렬하지 않고, 완료해도 자리를 지킨다.
 *
 * 값 변경은 setter 가 아니라 의미 있는 메서드로만 (complete, reopen, changeContent, moveTo, changeColor)
 * → 검증 규칙(내용 필수, 날짜 필수)이 어디서 바꾸든 똑같이 적용된다.
 *
 * 글자색(color)은 항목마다 고른다. 날짜 칸 배경색은 항목이 아니라 날짜의 값이라 CalendarDay 에 있다.
 *
 * 반복(recurrenceId): 반복 규칙(Recurrence)으로 만들어진 항목이면 그 규칙의 id. 만들어진 뒤에는 보통 항목과 똑같이 고치고 지울 수 있다.
 *
 * 보강 예정 (2단계~): 알림(Notification)
 */
@Entity
public class CalendarEntry {

    /** content 컬럼 길이 (JPA 기본값 255). 넘으면 DB 오류(500) 대신 도메인에서 400 으로 거절한다 */
    public static final int MAX_CONTENT_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, length = MAX_CONTENT_LENGTH)
    private String content;     // 사용자가 적은 그대로 (시각 표기 포함)

    private LocalTime time;     // content 에서 읽은 시작 시각. 없으면 시각 없는 할 일

    private LocalTime endTime;  // content 에서 읽은 끝 시각 (선택)

    @Column(nullable = false)
    private int position;       // 그날 목록에서의 순서 (1부터)

    private boolean done;

    @Column(length = 7)
    private String color;       // 글자색 #rrggbb, 없으면 기본색

    private Long recurrenceId;  // 반복 규칙 id, 반복 항목이 아니면 null

    protected CalendarEntry() {
    }

    public CalendarEntry(LocalDate date, String content, int position) {
        this.date = requireDate(date);
        this.position = requirePosition(position);
        this.done = false;
        changeContent(content);
    }

    public void complete() {
        this.done = true;
    }

    public void reopen() {
        this.done = false;
    }

    /** 내용을 바꾸면 시각도 다시 읽는다 */
    public void changeContent(String content) {
        this.content = requireContent(content);
        Optional<EntryTime> entryTime = EntryTime.findIn(this.content);
        this.time = entryTime.map(EntryTime::start).orElse(null);
        this.endTime = entryTime.map(EntryTime::end).orElse(null);
    }

    /** 글자색 변경. null 이면 기본색으로 되돌린다 */
    public void changeColor(String color) {
        this.color = ColorCode.normalize(color);
    }

    /** 다른 날짜로 옮기거나 같은 날 안에서 순서를 바꾼다 */
    public void moveTo(LocalDate date, int position) {
        this.date = requireDate(date);
        this.position = requirePosition(position);
    }

    /** 반복 규칙에 속하게 한다 */
    public void joinRecurrence(Long recurrenceId) {
        this.recurrenceId = recurrenceId;
    }

    public boolean hasTime() {
        return time != null;
    }

    private static LocalDate requireDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("날짜는 필수입니다");
        }
        return date;
    }

    private static String requireContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("내용은 비어 있을 수 없습니다");
        }
        String stripped = content.strip();
        if (stripped.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("내용은 " + MAX_CONTENT_LENGTH + "자까지 쓸 수 있습니다");
        }
        return stripped;
    }

    private static int requirePosition(int position) {
        if (position < 1) {
            throw new IllegalArgumentException("순서는 1부터입니다: " + position);
        }
        return position;
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public String getContent() { return content; }
    public LocalTime getTime() { return time; }
    public LocalTime getEndTime() { return endTime; }
    public int getPosition() { return position; }
    public boolean isDone() { return done; }
    public String getColor() { return color; }
    public Long getRecurrenceId() { return recurrenceId; }

    /** 예: "#3 2026-12-10 팀 회의 (15:00) [완료]" (LLM 도구 결과, 로그용). 시각은 내용에 이미 들어 있다 */
    @Override
    public String toString() {
        return "#" + id + " " + date + " " + content + (done ? " [완료]" : "");
    }
}
