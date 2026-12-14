package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import io.github.JamongFriend.HayaAi.calendar.domain.common.ColorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 설정 > 글꼴 및 색상 > 기타 색상 묶음. 모두 #rrggbb, null 이면 화면의 기본색.
 *
 * 기본색 값을 저장하지 않고 null 로 두는 이유: 기본색은 밝은/어두운 테마에 따라 다르고 화면(CSS)이 정한다.
 *
 * @param calendarBackground 날짜 칸 배경. 비치는 정도는 DisplayOptions.transparency 를 따른다
 * @param restDayBackground  쉬는 요일(RestDayOptions)과 공휴일 칸 배경
 * @param todayBorder        오늘 칸 테두리
 * @param headerButton       머리글 오른쪽 버튼
 * @param holidayText        공휴일 이름
 * @param solarTermText      24절기 이름
 */
@Embeddable
public record ColorOptions(
        @Column(name = "color_calendar_background", length = 7) String calendarBackground,
        @Column(name = "color_rest_day_background", length = 7) String restDayBackground,
        @Column(name = "color_today_border", length = 7) String todayBorder,
        @Column(name = "color_header_button", length = 7) String headerButton,
        @Column(name = "color_holiday_text", length = 7) String holidayText,
        @Column(name = "color_solar_term_text", length = 7) String solarTermText
) {
    public ColorOptions {
        calendarBackground = ColorCode.normalize(calendarBackground);
        restDayBackground = ColorCode.normalize(restDayBackground);
        todayBorder = ColorCode.normalize(todayBorder);
        headerButton = ColorCode.normalize(headerButton);
        holidayText = ColorCode.normalize(holidayText);
        solarTermText = ColorCode.normalize(solarTermText);
    }

    public static ColorOptions defaults() {
        return new ColorOptions(null, null, null, null, null, null);
    }
}
