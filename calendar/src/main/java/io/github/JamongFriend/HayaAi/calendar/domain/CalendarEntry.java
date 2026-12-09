package io.github.JamongFriend.HayaAi.calendar.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * [캘린더 항목] 달력의 날짜 칸에 적는 한 줄. (예: "12/10 15:00 팀 회의", "12/10 이력서 수정")
 *
 * "할 일"과 "일정"을 나누지 않고 하나로 다룬다
 * - 날짜는 필수, 시각은 선택
 *   - 시각 없음 → 그날 해야 할 일 (예: 이력서 수정)
 *   - 시각 있음 → 정해진 시각의 일정 (예: 15:00 회의)
 * - 둘 다 체크로 완료 처리할 수 있다
 * - 기존 아이(assistant)의 Todo 를 이 항목으로 통합했다. 아이는 calendar 모듈의 서비스를 통해 읽고 쓴다.
 *
 * 값 변경은 setter 가 아니라 의미 있는 메서드로만 (complete, reopen, changeContent, reschedule)
 * → 검증 규칙(내용 필수, 날짜 필수)이 어디서 바꾸든 똑같이 적용된다.
 *
 * 보강 예정 (2단계~): 색상, 반복 규칙, 알림(Notification), 정렬 순서
 */
@Entity
public class CalendarEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    private LocalTime time;     // 없으면 시각 없는 할 일

    @Column(nullable = false)
    private String content;

    private boolean done;

    protected CalendarEntry() {
    }

    public CalendarEntry(LocalDate date, LocalTime time, String content) {
        this.date = requireDate(date);
        this.time = time;
        this.content = requireContent(content);
        this.done = false;
    }

    public void complete() {
        this.done = true;
    }

    public void reopen() {
        this.done = false;
    }

    public void changeContent(String content) {
        this.content = requireContent(content);
    }

    public void reschedule(LocalDate date, LocalTime time) {
        this.date = requireDate(date);
        this.time = time;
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
        return content.strip();
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public String getContent() { return content; }
    public boolean isDone() { return done; }

    /** 예: "#3 2026-12-10 15:00 팀 회의 [완료]" (LLM 도구 결과, 로그용) */
    @Override
    public String toString() {
        return "#" + id + " " + date
                + (time != null ? " " + time : "")
                + " " + content
                + (done ? " [완료]" : "");
    }
}
