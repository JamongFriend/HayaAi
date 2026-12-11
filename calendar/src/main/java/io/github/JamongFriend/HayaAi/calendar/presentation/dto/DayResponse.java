package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.application.DaySnapshot;

import java.time.LocalDate;
import java.util.List;

/**
 * 하루 응답: 배경색 + 그날 목록 (적은 순서대로).
 *
 * 예: { "date": "2026-12-11", "backgroundColor": "#ffe0cc", "entries": [ ... ] }
 */
public record DayResponse(LocalDate date, String backgroundColor, List<CalendarEntryResponse> entries) {

    public static DayResponse from(DaySnapshot day) {
        return new DayResponse(day.date(), day.backgroundColor(),
                day.entries().stream().map(CalendarEntryResponse::from).toList());
    }
}
