package io.github.JamongFriend.HayaAi.assistant.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * [할 일] 사용자가 해야 할 일. "무엇을 해야 하나"만 담당한다.
 *
 * 다른 도메인과의 역할 구분
 * - 언제 알려줄지 / 알려줬는지 → Notification ("다시 알려줘" 요청도 Notification 을 하나 더 만드는 것)
 *   알림 시간(예: 2시간 전)은 Todo 에 두지 않는다 (결정됨)
 * - 부팅 시 오늘 할 일 말해주기 → Todo 의 일이 아니라 "브리핑" 기능 (AssistantService.morningBriefing)
 *
 * 보강 예정
 * - 시행 기간: 지금은 dueDate(날짜)만 있음. "오후 3시", "3일~5일 작업"을 표현하려면
 *   LocalDateTime 또는 시작/종료 시각이 필요하다
 *   → "2시간 전 알림"의 기준이 되므로 알림 구현 전에 먼저 보강
 * - 시각 없이 날짜만 있는 할 일도 허용 (이 경우 알림은 그날 오전 9시)
 * - 특정일 작업 목록: 날짜로 조회하는 리포지토리 메서드 + 도구(listTodosOn(date)) 추가
 *
 * 결정 필요 (TODO)
 * - 반복 할 일(예: 매주 월요일 보고서)을 지원할지
 * - "할 일"(마감 기한)과 "일정"(정해진 시각의 약속)을 나눌지 → Google Calendar 연동(4단계) 때 영향
 */
@Entity
public class Todo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    private LocalDate dueDate;   // 마감일 (없으면 null)

    private boolean done;

    protected Todo() {
    }

    public Todo(String title, LocalDate dueDate) {
        this.title = title;
        this.dueDate = dueDate;
        this.done = false;
    }

    public void complete() {
        this.done = true;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public LocalDate getDueDate() { return dueDate; }
    public boolean isDone() { return done; }

    @Override
    public String toString() {
        return "#" + id + " " + title
                + (dueDate != null ? " (마감: " + dueDate + ")" : "")
                + (done ? " [완료]" : "");
    }
}
