package io.github.JamongFriend.HayaAi.calendar.domain.lunar;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** 양력 → 한국 음력 (설날·추석 등 알려진 날로 확인) */
class LunarDateTest {

    @Test
    void 설날은_음력_1월_1일() {
        assertEquals(new LunarDate(2026, 1, 1, false), LunarDate.of(LocalDate.of(2026, 2, 17)));
        assertEquals(new LunarDate(2025, 1, 1, false), LunarDate.of(LocalDate.of(2025, 1, 29)));
    }

    @Test
    void 추석은_음력_8월_15일() {
        assertEquals(new LunarDate(2025, 8, 15, false), LunarDate.of(LocalDate.of(2025, 10, 6)));
        assertEquals(new LunarDate(2026, 8, 15, false), LunarDate.of(LocalDate.of(2026, 9, 25)));
    }

    @Test
    void 윤달() {
        LunarDate leap = LunarDate.of(LocalDate.of(2025, 7, 25)); // 2025 년 윤6월 1일
        assertEquals(new LunarDate(2025, 6, 1, true), leap);
        assertEquals("윤6.1", leap.label());
    }

    @Test
    void 설날_전_양력_2월은_음력으로_전년도_12월() {
        LunarDate lunar = LunarDate.of(LocalDate.of(2026, 2, 16));
        assertEquals(2025, lunar.year());
        assertEquals(12, lunar.month());
    }
}
