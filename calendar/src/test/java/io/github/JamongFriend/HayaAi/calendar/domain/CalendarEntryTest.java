package io.github.JamongFriend.HayaAi.calendar.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** 캘린더 항목 도메인 규칙 단위 테스트 (DB 없이 실행) */
class CalendarEntryTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    @Test
    void 시각_없이_만들면_할_일_항목이다() {
        CalendarEntry entry = new CalendarEntry(DAY, null, "이력서 수정");

        assertFalse(entry.hasTime());
        assertFalse(entry.isDone());
    }

    @Test
    void 내용의_앞뒤_공백은_제거된다() {
        CalendarEntry entry = new CalendarEntry(DAY, LocalTime.of(15, 0), "  팀 회의  ");

        assertEquals("팀 회의", entry.getContent());
    }

    @Test
    void 내용이_비어_있으면_만들_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> new CalendarEntry(DAY, null, " "));
    }

    @Test
    void 날짜가_없으면_만들_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> new CalendarEntry(null, null, "회의"));
    }

    @Test
    void 완료했다가_다시_되돌릴_수_있다() {
        CalendarEntry entry = new CalendarEntry(DAY, null, "이력서 수정");

        entry.complete();
        assertTrue(entry.isDone());

        entry.reopen();
        assertFalse(entry.isDone());
    }

    @Test
    void 일정을_옮기면_날짜와_시각이_바뀐다() {
        CalendarEntry entry = new CalendarEntry(DAY, LocalTime.of(15, 0), "팀 회의");

        entry.reschedule(DAY.plusDays(1), null);

        assertEquals(DAY.plusDays(1), entry.getDate());
        assertFalse(entry.hasTime());
    }

    @Test
    void 수정할_때도_내용_규칙이_적용된다() {
        CalendarEntry entry = new CalendarEntry(DAY, null, "이력서 수정");

        assertThrows(IllegalArgumentException.class, () -> entry.changeContent(""));
        assertEquals("이력서 수정", entry.getContent());
    }
}
