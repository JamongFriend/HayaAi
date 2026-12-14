package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.domain.lunar.LunarDate;

import java.time.LocalDate;

/** { "date": "2026-02-17", "year": 2026, "month": 1, "day": 1, "leapMonth": false, "label": "1.1" } */
public record LunarDateResponse(LocalDate date, int year, int month, int day, boolean leapMonth, String label) {

    public static LunarDateResponse of(LocalDate date, LunarDate lunar) {
        return new LunarDateResponse(date, lunar.year(), lunar.month(), lunar.day(), lunar.leapMonth(), lunar.label());
    }
}
