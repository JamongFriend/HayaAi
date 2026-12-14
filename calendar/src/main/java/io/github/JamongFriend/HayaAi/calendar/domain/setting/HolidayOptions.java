package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 설정 > 캘린더 > 휴일 표시 묶음. 지금은 대한민국 공휴일 표시 하나 (나라별 휴일 지역 선택은 필요해지면 추가).
 *
 * @param showHolidays 공휴일 표시: 날짜를 빨갛게, 이름을 날짜 옆에
 */
@Embeddable
public record HolidayOptions(
        @Column(name = "holiday_show") boolean showHolidays
) {
    public static HolidayOptions defaults() {
        return new HolidayOptions(true);
    }
}
