package io.github.JamongFriend.HayaAi.calendar.domain.setting;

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
        assertEquals(CellStyleOptions.defaults(), old.getCellStyle());
        assertEquals(CellDisplayOptions.defaults(), old.getCellDisplay());
        assertEquals(CellBehaviorOptions.defaults(), old.getCellBehavior());
        assertEquals(CellSoundOptions.defaults(), old.getCellSound());
        assertEquals(TextStyle.calendarDefaults(), old.getCalendarFont());
        assertEquals(TextStyle.entryDefaults(), old.getEntryFont());
        assertEquals(ColorOptions.defaults(), old.getColors());
        assertEquals(WeekOptions.defaults(), old.getWeek());
        assertEquals(RestDayOptions.defaults(), old.getRestDays());
        assertEquals(ShortcutOptions.defaults(), old.getShortcuts());
    }

    @Test
    void 묶음은_null로_바꿀_수_없다() {
        CalendarSetting setting = CalendarSetting.defaults();
        assertThrows(IllegalArgumentException.class, () -> setting.changeDisplay(null));
        assertThrows(IllegalArgumentException.class, () -> setting.changeLayout(null));
    }
}
