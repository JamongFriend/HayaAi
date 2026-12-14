package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDay;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayKind;

import java.time.LocalDate;

public record SpecialDayResponse(LocalDate date, String name, SpecialDayKind kind) {

    public static SpecialDayResponse from(SpecialDay day) {
        return new SpecialDayResponse(day.getDate(), day.getName(), day.getKind());
    }
}
