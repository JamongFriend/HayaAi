package io.github.JamongFriend.HayaAi.calendar.domain.specialday;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

/** 공휴일을 언제 다시 받을지 */
class SpecialDayYearTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final Instant now = Instant.parse("2026-12-11T06:00:00Z");
    private final Clock clock = Clock.fixed(now, SEOUL);

    @Test
    void 지난해는_다시_받지_않는다() {
        assertFalse(new SpecialDayYear(2025, now.minusSeconds(86_400L * 365)).isStale(clock));
    }

    @Test
    void 올해와_내년은_일주일이_지나면_다시_받는다() {
        assertFalse(new SpecialDayYear(2026, now.minus(SpecialDayYear.REFRESH_AFTER).plusSeconds(60)).isStale(clock));
        assertTrue(new SpecialDayYear(2026, now.minus(SpecialDayYear.REFRESH_AFTER).minusSeconds(60)).isStale(clock));
        assertTrue(new SpecialDayYear(2027, now.minus(SpecialDayYear.REFRESH_AFTER).minusSeconds(60)).isStale(clock));
    }
}
