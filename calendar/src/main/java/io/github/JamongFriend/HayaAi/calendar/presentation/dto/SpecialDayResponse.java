package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.domain.SpecialDay;
import io.github.JamongFriend.HayaAi.calendar.domain.SpecialDayKind;

import java.time.LocalDate;

public record SpecialDayResponse(LocalDate date, String name, SpecialDayKind kind) {

    public static SpecialDayResponse from(SpecialDay day) {
        return new SpecialDayResponse(day.getDate(), day.getName(), day.getKind());
    }
}
