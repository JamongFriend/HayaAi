package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;

import java.time.DayOfWeek;
import java.util.Set;

/**
 * 설정 > 고급 > 쉬는 날 묶음. 매주 쉬는 요일을 색으로 구분한다. 공휴일(HolidayOptions)과는 따로다.
 *
 * @param show 쉬는 요일을 색으로 구분할지
 * @param days 쉬는 요일. 비어 있을 수 있다. 컬럼 하나에 "SATURDAY,SUNDAY" 로 저장 (DayOfWeekSetConverter)
 */
@Embeddable
public record RestDayOptions(
        @Column(name = "rest_day_show") boolean show,
        @Convert(converter = DayOfWeekSetConverter.class) @Column(name = "rest_day_days", length = 70) Set<DayOfWeek> days
) {
    public RestDayOptions {
        if (days == null) {
            throw new IllegalArgumentException("쉬는 요일은 필수입니다 (없으면 빈 목록)");
        }
        days = Set.copyOf(days);   // record 는 얕은 불변이라, 밖에서 원본을 바꿔도 영향이 없게 복사
    }

    public static RestDayOptions defaults() {
        return new RestDayOptions(true, Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
    }
}
