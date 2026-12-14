package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 캘린더 탭 > 스타일 설정 규칙 */
class LayoutOptionsTest {

    @Test
    void 기본값은_변동_월_6행_지나간_주_1() {
        assertEquals(new LayoutOptions(CalendarStyle.ROLLING_MONTH, 6, 1), LayoutOptions.defaults());
    }

    @Test
    void 보기_방식은_필수() {
        assertThrows(IllegalArgumentException.class, () -> new LayoutOptions(null, 6, 1));
    }

    @Test
    void 최대_행은_정해진_범위() {
        assertThrows(IllegalArgumentException.class, () -> new LayoutOptions(CalendarStyle.FULL_MONTH, LayoutOptions.MIN_ROWS - 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new LayoutOptions(CalendarStyle.FULL_MONTH, LayoutOptions.MAX_ROWS + 1, 0));
        assertDoesNotThrow(() -> new LayoutOptions(CalendarStyle.FULL_MONTH, LayoutOptions.MAX_ROWS, 0));
    }

    @Test
    void 지나간_주는_0이상_최대값_이하() {
        assertThrows(IllegalArgumentException.class, () -> new LayoutOptions(CalendarStyle.FULL_MONTH, 6, -1));
        assertThrows(IllegalArgumentException.class, () -> new LayoutOptions(CalendarStyle.FULL_MONTH, 6, LayoutOptions.MAX_PAST_WEEKS + 1));
    }

    @Test
    void 지나간_주가_최대_행보다_작아야_오늘이_보인다() {
        assertThrows(IllegalArgumentException.class, () -> new LayoutOptions(CalendarStyle.ROLLING_MONTH, 3, 3));
        assertDoesNotThrow(() -> new LayoutOptions(CalendarStyle.ROLLING_MONTH, 3, 2));
    }
}
