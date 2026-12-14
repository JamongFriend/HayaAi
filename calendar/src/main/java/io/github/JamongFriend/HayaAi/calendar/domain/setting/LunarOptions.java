package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 설정 > 캘린더 > 음력 및 절기 표시 묶음.
 *
 * @param showLunar      음력 표시: 날짜 칸마다 음력 날짜 (예: 10.23, 윤6.1)
 * @param showSolarTerms 절기 표시: 24절기 이름 (예: 대설). 공휴일과 달리 빨갛게 하지 않는다
 */
@Embeddable
public record LunarOptions(
        @Column(name = "lunar_show_lunar") boolean showLunar,
        @Column(name = "lunar_show_solar_terms") boolean showSolarTerms
) {
    public static LunarOptions defaults() {
        return new LunarOptions(false, true);
    }
}
