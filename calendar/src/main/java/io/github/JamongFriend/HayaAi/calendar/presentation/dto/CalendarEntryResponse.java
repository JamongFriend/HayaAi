package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.JamongFriend.HayaAi.calendar.domain.CalendarEntry;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 항목 응답 (DTO).
 *
 * 엔티티를 그대로 내보내지 않는 이유
 * - 응답 형식이 바뀌어도 도메인을 건드리지 않는다 (예: 필드 이름 변경, 표시용 값 추가)
 * - 엔티티에 필드를 추가했을 때 의도치 않게 API 로 노출되는 것을 막는다
 *
 * 예: { "id": 3, "date": "2026-12-10", "time": "15:00", "content": "팀 회의", "done": false }
 */
public record CalendarEntryResponse(
        Long id,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime time,
        String content,
        boolean done
) {
    public static CalendarEntryResponse from(CalendarEntry entry) {
        return new CalendarEntryResponse(
                entry.getId(), entry.getDate(), entry.getTime(), entry.getContent(), entry.isDone());
    }
}
