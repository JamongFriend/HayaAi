package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.domain.setting.CalendarSetting;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CalendarStyle;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CellBehaviorOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CellDisplayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CellSoundOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CellStyleOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.ColorOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.DisplayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.EditSound;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.EntryMarker;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.HolidayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.LayoutOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.LunarOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.RestDayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.ShortcutOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.TextStyle;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.WeekOptions;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

/**
 * 캘린더 설정 요청/응답 본문. 요청과 응답 모양이 같아서 하나로 쓴다 (GET 으로 받은 것을 고쳐서 PUT).
 *
 * 예: { "layout":  { "style": "ROLLING_MONTH", "maxRows": 6, "pastWeeks": 1 },
 *       "display": { "monthGap": true, "weekNumbers": false, "shadow": false, "glass": false, "transparency": 20 },
 *       "holiday": { "show": true },
 *       "lunar":   { "showLunar": false, "showSolarTerms": true },
 *       "cellStyle":    { "marker": "NUMBER", "cellGap": 2, "lineGap": 0 },
 *       "cellDisplay":  { "editorCheckbox": true, "cellCheckbox": false, "singleLine": false, "showDone": true, "doneIcon": true },
 *       "cellBehavior": { "doneToBottom": false, "sortByTime": false, "autoHeight": false },
 *       "cellSound":    { "editSaved": "NONE" },
 *       "calendarFont": { "family": "메이플스토리", "size": 13, "bold": true, "italic": false, "color": null },
 *       "entryFont":    { "family": null, "size": 13, "bold": false, "italic": false, "color": "#ffffff" },
 *       "colors":       { "calendarBackground": "#b3d1ff", "restDayBackground": null, "todayBorder": null,
 *                         "headerButton": null, "holidayText": null, "solarTermText": null },
 *       "week":         { "startDay": "SUNDAY", "firstWeek": 1 },
 *       "restDays":     { "show": true, "days": ["SATURDAY", "SUNDAY"] },
 *       "shortcuts":    { "toggleDone": { "enabled": false, "keys": "Ctrl+Alt+F" }, "saveEdit": { "enabled": false, "keys": "Ctrl+Alt+E" } } }
 * 글꼴 이름(family)과 색은 null 이면 기본값.
 *
 * 도메인 record(LayoutOptions)를 그대로 내보내지 않고 DTO 를 둔 이유:
 * 도메인 이름/구조를 바꿔도 화면과 약속한 JSON 모양은 그대로 둘 수 있게.
 */
public record CalendarSettingDto(Layout layout, Display display, Holiday holiday, Lunar lunar,
                                 CellStyle cellStyle, CellDisplay cellDisplay, CellBehavior cellBehavior, CellSound cellSound,
                                 Text calendarFont, Text entryFont, Colors colors,
                                 Week week, RestDays restDays, Shortcuts shortcuts) {

    /** 캘린더 탭 > 스타일 */
    public record Layout(CalendarStyle style, int maxRows, int pastWeeks) {
    }

    /** 캘린더 탭 > 디스플레이 효과 */
    public record Display(boolean monthGap, boolean weekNumbers, boolean shadow, boolean glass, int transparency) {
    }

    /** 캘린더 탭 > 휴일 표시 */
    public record Holiday(boolean show) {
    }

    /** 캘린더 탭 > 음력 및 절기 표시 */
    public record Lunar(boolean showLunar, boolean showSolarTerms) {
    }

    /** 셀 탭 > 스타일 */
    public record CellStyle(EntryMarker marker, int cellGap, int lineGap) {
    }

    /** 셀 탭 > 표시 */
    public record CellDisplay(boolean editorCheckbox, boolean cellCheckbox, boolean singleLine, boolean showDone, boolean doneIcon) {
    }

    /** 셀 탭 > 동작 */
    public record CellBehavior(boolean doneToBottom, boolean sortByTime, boolean autoHeight) {
    }

    /** 셀 탭 > 소리 */
    public record CellSound(EditSound editSaved) {
    }

    /** 글꼴 및 색상 탭 > 캘린더 글꼴, 항목 글꼴 */
    public record Text(String family, int size, boolean bold, boolean italic, String color) {

        static Text from(TextStyle t) {
            return new Text(t.family(), t.size(), t.bold(), t.italic(), t.color());
        }
    }

    /** 글꼴 및 색상 탭 > 기타 색상 */
    public record Colors(String calendarBackground, String restDayBackground, String todayBorder,
                         String headerButton, String holidayText, String solarTermText) {
    }

    /** 고급 탭 > 주 */
    public record Week(DayOfWeek startDay, int firstWeek) {
    }

    /** 고급 탭 > 쉬는 날 */
    public record RestDays(boolean show, List<DayOfWeek> days) {
    }

    /** 고급 탭 > 단축키 */
    public record Shortcuts(Shortcut toggleDone, Shortcut saveEdit) {
    }

    public record Shortcut(boolean enabled, String keys) {
    }

    public static CalendarSettingDto from(CalendarSetting setting) {
        LayoutOptions l = setting.getLayout();
        DisplayOptions d = setting.getDisplay();
        CellStyleOptions cs = setting.getCellStyle();
        CellDisplayOptions cd = setting.getCellDisplay();
        CellBehaviorOptions cb = setting.getCellBehavior();
        ColorOptions c = setting.getColors();
        ShortcutOptions s = setting.getShortcuts();
        return new CalendarSettingDto(
                new Layout(l.style(), l.maxRows(), l.pastWeeks()),
                new Display(d.monthGap(), d.weekNumbers(), d.shadow(), d.glass(), d.transparency()),
                new Holiday(setting.getHoliday().showHolidays()),
                new Lunar(setting.getLunar().showLunar(), setting.getLunar().showSolarTerms()),
                new CellStyle(cs.marker(), cs.cellGap(), cs.lineGap()),
                new CellDisplay(cd.editorCheckbox(), cd.cellCheckbox(), cd.singleLine(), cd.showDone(), cd.doneIcon()),
                new CellBehavior(cb.doneToBottom(), cb.sortByTime(), cb.autoHeight()),
                new CellSound(setting.getCellSound().editSaved()),
                Text.from(setting.getCalendarFont()),
                Text.from(setting.getEntryFont()),
                new Colors(c.calendarBackground(), c.restDayBackground(), c.todayBorder(),
                        c.headerButton(), c.holidayText(), c.solarTermText()),
                new Week(setting.getWeek().startDay(), setting.getWeek().firstWeek()),
                new RestDays(setting.getRestDays().show(), setting.getRestDays().days().stream().sorted().toList()),
                new Shortcuts(new Shortcut(s.toggleDoneEnabled(), s.toggleDoneKeys()), new Shortcut(s.saveEditEnabled(), s.saveEditKeys())));
    }

    /** 저장할 설정으로 바꾼다. 묶음이 빠졌거나 값이 규칙에 어긋나면 여기서 예외 → 400 */
    public CalendarSetting toSetting() {
        return new CalendarSetting(toLayoutOptions(), toDisplayOptions(), toHolidayOptions(), toLunarOptions(),
                toCellStyleOptions(), toCellDisplayOptions(), toCellBehaviorOptions(), toCellSoundOptions(),
                toTextStyle("calendarFont", calendarFont), toTextStyle("entryFont", entryFont), toColorOptions(),
                toWeekOptions(), toRestDayOptions(), toShortcutOptions());
    }

    /** 검증은 도메인(LayoutOptions 생성자)이 한다 */
    private LayoutOptions toLayoutOptions() {
        if (layout == null) {
            throw new IllegalArgumentException("layout 은 필수입니다");
        }
        return new LayoutOptions(layout.style(), layout.maxRows(), layout.pastWeeks());
    }

    private DisplayOptions toDisplayOptions() {
        if (display == null) {
            throw new IllegalArgumentException("display 는 필수입니다");
        }
        return new DisplayOptions(display.monthGap(), display.weekNumbers(), display.shadow(), display.glass(), display.transparency());
    }

    private HolidayOptions toHolidayOptions() {
        if (holiday == null) {
            throw new IllegalArgumentException("holiday 는 필수입니다");
        }
        return new HolidayOptions(holiday.show());
    }

    private LunarOptions toLunarOptions() {
        if (lunar == null) {
            throw new IllegalArgumentException("lunar 는 필수입니다");
        }
        return new LunarOptions(lunar.showLunar(), lunar.showSolarTerms());
    }

    private CellStyleOptions toCellStyleOptions() {
        if (cellStyle == null) {
            throw new IllegalArgumentException("cellStyle 은 필수입니다");
        }
        return new CellStyleOptions(cellStyle.marker(), cellStyle.cellGap(), cellStyle.lineGap());
    }

    private CellDisplayOptions toCellDisplayOptions() {
        if (cellDisplay == null) {
            throw new IllegalArgumentException("cellDisplay 는 필수입니다");
        }
        return new CellDisplayOptions(cellDisplay.editorCheckbox(), cellDisplay.cellCheckbox(), cellDisplay.singleLine(), cellDisplay.showDone(), cellDisplay.doneIcon());
    }

    private CellBehaviorOptions toCellBehaviorOptions() {
        if (cellBehavior == null) {
            throw new IllegalArgumentException("cellBehavior 는 필수입니다");
        }
        return new CellBehaviorOptions(cellBehavior.doneToBottom(), cellBehavior.sortByTime(), cellBehavior.autoHeight());
    }

    private CellSoundOptions toCellSoundOptions() {
        if (cellSound == null) {
            throw new IllegalArgumentException("cellSound 는 필수입니다");
        }
        return new CellSoundOptions(cellSound.editSaved());
    }

    private static TextStyle toTextStyle(String name, Text text) {
        if (text == null) {
            throw new IllegalArgumentException(name + " 는 필수입니다");
        }
        return new TextStyle(text.family(), text.size(), text.bold(), text.italic(), text.color());
    }

    private ColorOptions toColorOptions() {
        if (colors == null) {
            throw new IllegalArgumentException("colors 는 필수입니다");
        }
        return new ColorOptions(colors.calendarBackground(), colors.restDayBackground(), colors.todayBorder(),
                colors.headerButton(), colors.holidayText(), colors.solarTermText());
    }

    private WeekOptions toWeekOptions() {
        if (week == null) {
            throw new IllegalArgumentException("week 는 필수입니다");
        }
        return new WeekOptions(week.startDay(), week.firstWeek());
    }

    private RestDayOptions toRestDayOptions() {
        if (restDays == null || restDays.days() == null || restDays.days().contains(null)) {
            throw new IllegalArgumentException("restDays 와 쉬는 요일 목록은 필수입니다 (없으면 빈 목록)");
        }
        return new RestDayOptions(restDays.show(), Set.copyOf(restDays.days()));   // 같은 요일이 두 번 와도 하나로
    }

    private ShortcutOptions toShortcutOptions() {
        if (shortcuts == null || shortcuts.toggleDone() == null || shortcuts.saveEdit() == null) {
            throw new IllegalArgumentException("shortcuts 는 필수입니다");
        }
        return new ShortcutOptions(shortcuts.toggleDone().enabled(), shortcuts.toggleDone().keys(),
                shortcuts.saveEdit().enabled(), shortcuts.saveEdit().keys());
    }
}
