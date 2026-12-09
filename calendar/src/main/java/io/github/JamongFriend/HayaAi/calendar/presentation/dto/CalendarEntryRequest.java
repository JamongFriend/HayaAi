package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 항목 추가/수정 요청 본문 (DTO).
 *
 * 예: { "date": "2026-12-10", "time": "15:00", "content": "팀 회의" }
 *     시각 없는 할 일이면 time 을 빼거나 null
 *
 * 값 검증(날짜 필수, 내용 필수)은 여기서 하지 않고 도메인(CalendarEntry)이 한다.
 * → 화면에서 오든 아이(LLM 도구)에서 오든 같은 규칙이 적용된다.
 */
public record CalendarEntryRequest(
        LocalDate date,
        LocalTime time,
        String content
) {
}
