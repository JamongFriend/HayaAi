package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.DayOfWeek;

/**
 * 설정 > 고급 > 주 묶음.
 *
 * @param startDay  달력 한 줄의 첫 요일
 * @param firstWeek 그 해의 몇 번째 주(ISO)를 1주로 셀지. 예: 개강이 10주차면 10 → 개강 주가 1주. 1 이면 그대로
 */
@Embeddable
public record WeekOptions(
        @Enumerated(EnumType.STRING) @Column(name = "week_start_day", length = 10) DayOfWeek startDay,
        @Column(name = "week_first_week") int firstWeek
) {
    /** 1년은 최대 53주 (ISO 8601) */
    public static final int MAX_WEEK = 53;

    public WeekOptions {
        if (startDay == null) {
            throw new IllegalArgumentException("시작 요일은 필수입니다");
        }
        if (firstWeek < 1 || firstWeek > MAX_WEEK) {
            throw new IllegalArgumentException("첫 번째 주는 1~" + MAX_WEEK + " 사이여야 합니다: " + firstWeek);
        }
    }

    public static WeekOptions defaults() {
        return new WeekOptions(DayOfWeek.SUNDAY, 1);
    }
}
