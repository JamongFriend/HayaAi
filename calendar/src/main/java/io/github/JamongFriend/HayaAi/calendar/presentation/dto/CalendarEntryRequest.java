package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import java.time.LocalDate;

/**
 * 항목 한 개 추가/수정 요청 본문 (DTO).
 *
 * 예: { "date": "2026-12-10", "content": "팀 회의 (15:00)" }
 *     시각은 따로 보내지 않고 내용에 괄호로 적는다. 서버(도메인)가 읽어서 time/endTime 을 채운다
 *
 * 값 검증(날짜 필수, 내용 필수)은 여기서 하지 않고 도메인(CalendarEntry)이 한다.
 * → 화면에서 오든 아이(LLM 도구)에서 오든 같은 규칙이 적용된다.
 */
public record CalendarEntryRequest(
        LocalDate date,
        String content
) {
}
