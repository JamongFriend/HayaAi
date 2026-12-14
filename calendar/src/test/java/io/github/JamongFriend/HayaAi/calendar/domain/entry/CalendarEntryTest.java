package io.github.JamongFriend.HayaAi.calendar.domain.entry;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** 캘린더 항목 도메인 규칙 단위 테스트 (DB 없이 실행) */
class CalendarEntryTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    @Test
    void 시각_표기가_없으면_할_일_항목이다() {
        CalendarEntry entry = new CalendarEntry(DAY, "이력서 수정", 1);

        assertFalse(entry.hasTime());
        assertFalse(entry.isDone());
    }

    @Test
    void 내용의_시각_표기를_읽어_시각을_채운다() {
        CalendarEntry entry = new CalendarEntry(DAY, "알바 (17:30 - 20:30)", 1);

        assertEquals("알바 (17:30 - 20:30)", entry.getContent());   // 내용은 적은 그대로
        assertEquals(LocalTime.of(17, 30), entry.getTime());
        assertEquals(LocalTime.of(20, 30), entry.getEndTime());
    }

    @Test
    void 내용을_고치면_시각도_다시_읽는다() {
        CalendarEntry entry = new CalendarEntry(DAY, "팀 회의 (15:00)", 1);

        entry.changeContent("팀 회의 (16:00)");
        assertEquals(LocalTime.of(16, 0), entry.getTime());

        entry.changeContent("팀 회의 취소");
        assertFalse(entry.hasTime());
        assertNull(entry.getEndTime());
    }

    @Test
    void 내용의_앞뒤_공백은_제거된다() {
        CalendarEntry entry = new CalendarEntry(DAY, "  팀 회의  ", 1);

        assertEquals("팀 회의", entry.getContent());
    }

    @Test
    void 내용이_비어_있으면_만들_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> new CalendarEntry(DAY, " ", 1));
    }

    @Test
    void 내용이_너무_길면_만들_수_없다() {
        String tooLong = "가".repeat(CalendarEntry.MAX_CONTENT_LENGTH + 1);

        assertThrows(IllegalArgumentException.class, () -> new CalendarEntry(DAY, tooLong, 1));
    }

    @Test
    void 날짜가_없으면_만들_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> new CalendarEntry(null, "회의", 1));
    }

    @Test
    void 순서는_1부터다() {
        assertThrows(IllegalArgumentException.class, () -> new CalendarEntry(DAY, "회의", 0));
    }

    @Test
    void 완료했다가_다시_되돌릴_수_있다() {
        CalendarEntry entry = new CalendarEntry(DAY, "이력서 수정", 1);

        entry.complete();
        assertTrue(entry.isDone());

        entry.reopen();
        assertFalse(entry.isDone());
    }

    @Test
    void 옮기면_날짜와_순서가_바뀐다() {
        CalendarEntry entry = new CalendarEntry(DAY, "팀 회의 (15:00)", 1);

        entry.moveTo(DAY.plusDays(1), 3);

        assertEquals(DAY.plusDays(1), entry.getDate());
        assertEquals(3, entry.getPosition());
        assertEquals(LocalTime.of(15, 0), entry.getTime());   // 시각은 내용을 따르므로 그대로
    }

    @Test
    void 글자색은_소문자_rrggbb_로_저장되고_null_이면_기본색이다() {
        CalendarEntry entry = new CalendarEntry(DAY, "운동", 1);
        assertNull(entry.getColor());

        entry.changeColor("#B388FF");
        assertEquals("#b388ff", entry.getColor());

        assertThrows(IllegalArgumentException.class, () -> entry.changeColor("purple"));
        assertEquals("#b388ff", entry.getColor());   // 잘못된 값이면 바뀌지 않는다
    }

    @Test
    void 수정할_때도_내용_규칙이_적용된다() {
        CalendarEntry entry = new CalendarEntry(DAY, "이력서 수정", 1);

        assertThrows(IllegalArgumentException.class, () -> entry.changeContent(""));
        assertEquals("이력서 수정", entry.getContent());
    }
}
