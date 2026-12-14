package io.github.JamongFriend.HayaAi.calendar.domain.specialday;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * 어느 해의 특일(공휴일, 절기)을 언제 받아 왔는지. "받았는데 특일이 없음"과 "아직 안 받음"을 구분하려고 따로 둔다.
 *
 * 다시 받을지(isStale)는 도메인 규칙으로 여기서 정한다:
 *   - 지난해: 바뀌지 않으므로 다시 받지 않는다
 *   - 올해·내년 이후: 선거일, 임시공휴일이 나중에 지정되므로 REFRESH_AFTER 가 지나면 다시 받는다
 */
@Entity
public class SpecialDayYear {

    public static final Duration REFRESH_AFTER = Duration.ofDays(7);

    @Id
    private Integer year;

    private Instant fetchedAt;

    protected SpecialDayYear() {
    }

    public SpecialDayYear(int year, Instant fetchedAt) {
        this.year = year;
        this.fetchedAt = fetchedAt;
    }

    public boolean isStale(Clock clock) {
        int thisYear = clock.instant().atZone(clock.getZone()).getYear();
        if (year < thisYear) {
            return false;
        }
        return fetchedAt.plus(REFRESH_AFTER).isBefore(clock.instant());
    }

    public Integer getYear() { return year; }
    public Instant getFetchedAt() { return fetchedAt; }
}
