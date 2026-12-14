package io.github.JamongFriend.HayaAi.calendar.domain.recurrence;

import io.github.JamongFriend.HayaAi.calendar.domain.lunar.LunarDate;

import java.time.LocalDate;

/**
 * 반복 주기와 날짜 계산.
 *
 * 날짜는 "앞 회차 + 한 달"이 아니라 늘 기준일에서 n 번째로 계산한다.
 * 앞 회차에 더하면 1/31 → 2/28 → 3/28 처럼 말일이 한 번 당겨진 뒤 돌아오지 않는다. 기준일에서 계산하면 1/31 → 2/28 → 3/31.
 */
public enum RecurrenceFrequency {

    DAILY {
        @Override
        public LocalDate dateAt(LocalDate anchor, int n) {
            return anchor.plusDays(n);
        }
    },

    /** 기준일과 같은 요일 */
    WEEKLY {
        @Override
        public LocalDate dateAt(LocalDate anchor, int n) {
            return anchor.plusWeeks(n);
        }
    },

    /** 기준일과 같은 날짜. 그 날짜가 없는 달은 말일 */
    MONTHLY {
        @Override
        public LocalDate dateAt(LocalDate anchor, int n) {
            return anchor.plusMonths(n);
        }
    },

    /** 2월 29일은 평년에 2월 28일 */
    YEARLY {
        @Override
        public LocalDate dateAt(LocalDate anchor, int n) {
            return anchor.plusYears(n);
        }
    },

    /** 음력으로 같은 날짜 (음력 생일, 제사) */
    LUNAR_YEARLY {
        @Override
        public LocalDate dateAt(LocalDate anchor, int n) {
            return LunarDate.anniversaryOf(anchor, n);
        }
    };

    /** 기준일(0번째)에서 n 번째 날짜. n 이 커지면 날짜도 늘 뒤로 간다 */
    public abstract LocalDate dateAt(LocalDate anchor, int n);
}
