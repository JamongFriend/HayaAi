package io.github.JamongFriend.HayaAi.calendar.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CalendarSettingTest {

    @Test
    void 묶음을_추가하기_전에_저장된_행은_빈_묶음을_기본값으로_채운다() {
        // JPA 가 컬럼이 모두 빈 묶음을 null 로 읽은 상태와 같다
        CalendarSetting old = new CalendarSetting();

        old.fillMissingGroups();

        assertEquals(LayoutOptions.defaults(), old.getLayout());
        assertEquals(DisplayOptions.defaults(), old.getDisplay());
        assertEquals(HolidayOptions.defaults(), old.getHoliday());
        assertEquals(LunarOptions.defaults(), old.getLunar());
    }

    @Test
    void 묶음은_null로_바꿀_수_없다() {
        CalendarSetting setting = CalendarSetting.defaults();
        assertThrows(IllegalArgumentException.class, () -> setting.changeDisplay(null));
        assertThrows(IllegalArgumentException.class, () -> setting.changeLayout(null));
    }
}
