package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 항목 응답 (DTO).
 *
 * 엔티티를 그대로 내보내지 않는 이유
 * - 응답 형식이 바뀌어도 도메인을 건드리지 않는다 (예: 필드 이름 변경, 표시용 값 추가)
 * - 엔티티에 필드를 추가했을 때 의도치 않게 API 로 노출되는 것을 막는다
 *
 * 예: { "id": 3, "date": "2026-12-10", "content": "알바 (17:30 - 20:30)",
 *       "time": "17:30", "endTime": "20:30", "position": 2, "done": false, "color": "#b388ff", "recurrenceId": null }
 * time/endTime 은 content 에서 읽은 값 (읽기 전용). 화면은 content 를 그대로 보여 주면 된다
 */
public record CalendarEntryResponse(
        Long id,
        LocalDate date,
        String content,
        @JsonFormat(pattern = "HH:mm") LocalTime time,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        int position,
        boolean done,
        String color,    // 글자색 #rrggbb, 기본색이면 null
        Long recurrenceId   // 반복 항목이면 규칙 id, 아니면 null
) {
    public static CalendarEntryResponse from(CalendarEntry entry) {
        return new CalendarEntryResponse(
                entry.getId(), entry.getDate(), entry.getContent(),
                entry.getTime(), entry.getEndTime(), entry.getPosition(), entry.isDone(), entry.getColor(),
                entry.getRecurrenceId());
    }
}
