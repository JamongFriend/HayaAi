package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.domain.day.CalendarDay;

import java.time.LocalDate;

/**
 * 날짜 칸 꾸밈 (월간 달력용). 꾸민 날만 내려간다.
 *
 * 예: { "date": "2026-12-11", "backgroundColor": "#ffe0cc" }
 */
public record DayStyleResponse(LocalDate date, String backgroundColor) {

    public static DayStyleResponse from(CalendarDay day) {
        return new DayStyleResponse(day.getDate(), day.getBackgroundColor());
    }
}
