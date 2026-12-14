package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 고급 탭 설정 규칙 */
class AdvancedOptionsTest {

    private final DayOfWeekSetConverter converter = new DayOfWeekSetConverter();

    @Test
    void 첫_번째_주는_1에서_53까지() {
        assertDoesNotThrow(() -> new WeekOptions(DayOfWeek.MONDAY, WeekOptions.MAX_WEEK));
        assertThrows(IllegalArgumentException.class, () -> new WeekOptions(DayOfWeek.MONDAY, 0));
        assertThrows(IllegalArgumentException.class, () -> new WeekOptions(DayOfWeek.MONDAY, WeekOptions.MAX_WEEK + 1));
        assertThrows(IllegalArgumentException.class, () -> new WeekOptions(null, 1));
    }

    @Test
    void 쉬는_요일은_컬럼_하나로_저장했다가_그대로_읽는다() {
        Set<DayOfWeek> days = Set.of(DayOfWeek.SUNDAY, DayOfWeek.FRIDAY);

        assertEquals("FRIDAY,SUNDAY", converter.convertToDatabaseColumn(days));
        assertEquals(days, converter.convertToEntityAttribute("FRIDAY,SUNDAY"));
    }

    @Test
    void 쉬는_요일이_없어도_된다() {
        assertEquals("", converter.convertToDatabaseColumn(Set.of()));
        assertEquals(Set.of(), converter.convertToEntityAttribute(""));
    }

    @Test
    void 단축키는_Ctrl_이나_Alt_와_함께() {
        for (String keys : new String[]{"Ctrl+Alt+F", "Ctrl+1", "Alt+Shift+F12"}) {
            assertDoesNotThrow(() -> new ShortcutOptions(true, keys, true, "Ctrl+Alt+E"), keys);
        }
        for (String keys : new String[]{null, "", "F", "Shift+F", "Alt+Ctrl+F", "Ctrl+F13", "Ctrl+Alt+f"}) {
            assertThrows(IllegalArgumentException.class, () -> new ShortcutOptions(true, keys, true, "Ctrl+Alt+E"), keys);
        }
    }

    @Test
    void 두_단축키는_같을_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> new ShortcutOptions(true, "Ctrl+Alt+E", false, "Ctrl+Alt+E"));
    }
}
