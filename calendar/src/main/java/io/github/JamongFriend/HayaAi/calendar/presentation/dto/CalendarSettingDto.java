package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.domain.CalendarSetting;
import io.github.JamongFriend.HayaAi.calendar.domain.CalendarStyle;
import io.github.JamongFriend.HayaAi.calendar.domain.DisplayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.HolidayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.LayoutOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.LunarOptions;

/**
 * 캘린더 설정 요청/응답 본문. 요청과 응답 모양이 같아서 하나로 쓴다 (GET 으로 받은 것을 고쳐서 PUT).
 *
 * 예: { "layout":  { "style": "ROLLING_MONTH", "maxRows": 6, "pastWeeks": 1 },
 *       "display": { "monthGap": true, "weekNumbers": false, "shadow": false, "glass": false, "transparency": 20 },
 *       "holiday": { "show": true },
 *       "lunar":   { "showLunar": false, "showSolarTerms": true } }
 *
 * 도메인 record(LayoutOptions)를 그대로 내보내지 않고 DTO 를 둔 이유:
 * 도메인 이름/구조를 바꿔도 화면과 약속한 JSON 모양은 그대로 둘 수 있게.
 */
public record CalendarSettingDto(Layout layout, Display display, Holiday holiday, Lunar lunar) {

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

    public static CalendarSettingDto from(CalendarSetting setting) {
        LayoutOptions l = setting.getLayout();
        DisplayOptions d = setting.getDisplay();
        return new CalendarSettingDto(
                new Layout(l.style(), l.maxRows(), l.pastWeeks()),
                new Display(d.monthGap(), d.weekNumbers(), d.shadow(), d.glass(), d.transparency()),
                new Holiday(setting.getHoliday().showHolidays()),
                new Lunar(setting.getLunar().showLunar(), setting.getLunar().showSolarTerms()));
    }

    /** 검증은 도메인(LayoutOptions 생성자)이 한다 */
    public LayoutOptions toLayoutOptions() {
        if (layout == null) {
            throw new IllegalArgumentException("layout 은 필수입니다");
        }
        return new LayoutOptions(layout.style(), layout.maxRows(), layout.pastWeeks());
    }

    public DisplayOptions toDisplayOptions() {
        if (display == null) {
            throw new IllegalArgumentException("display 는 필수입니다");
        }
        return new DisplayOptions(display.monthGap(), display.weekNumbers(), display.shadow(), display.glass(), display.transparency());
    }

    public HolidayOptions toHolidayOptions() {
        if (holiday == null) {
            throw new IllegalArgumentException("holiday 는 필수입니다");
        }
        return new HolidayOptions(holiday.show());
    }

    public LunarOptions toLunarOptions() {
        if (lunar == null) {
            throw new IllegalArgumentException("lunar 는 필수입니다");
        }
        return new LunarOptions(lunar.showLunar(), lunar.showSolarTerms());
    }
}
