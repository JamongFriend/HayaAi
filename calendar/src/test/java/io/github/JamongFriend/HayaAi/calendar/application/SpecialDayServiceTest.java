package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDay;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayKind;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayYear;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.SpecialDayRepository;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.SpecialDayYearRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/** 특일 캐시 + 외부 API 장애 처리 (모두 mock → DB, 네트워크 없이) */
class SpecialDayServiceTest {

    private final Instant now = Instant.parse("2026-12-11T06:00:00Z");
    private MutableClock clock;
    private SpecialDayRepository holidays;
    private SpecialDayYearRepository years;
    private SpecialDayStore store;
    private SpecialDaySource source;
    private SpecialDayService service;

    private final LocalDate from = LocalDate.of(2026, 12, 1);
    private final LocalDate to = LocalDate.of(2026, 12, 31);
    private final List<SpecialDaySource.Entry> fetched = List.of(new SpecialDaySource.Entry(LocalDate.of(2026, 12, 25), "기독탄신일", SpecialDayKind.HOLIDAY));

    @BeforeEach
    void setUp() {
        clock = new MutableClock(now);
        holidays = mock(SpecialDayRepository.class);
        years = mock(SpecialDayYearRepository.class);
        store = mock(SpecialDayStore.class);
        source = mock(SpecialDaySource.class);
        service = new SpecialDayService(holidays, years, store, source, clock);
        given(source.isAvailable()).willReturn(true);
        given(years.findById(anyInt())).willReturn(Optional.empty());
        given(holidays.findByDateBetweenOrderByDateAscIdAsc(from, to)).willReturn(List.of(new SpecialDay(LocalDate.of(2026, 12, 25), "기독탄신일", SpecialDayKind.HOLIDAY)));
    }

    @Test
    void 처음_보는_해는_받아서_저장한_뒤_DB에서_읽는다() {
        given(source.fetchYear(2026)).willReturn(fetched);

        List<SpecialDay> result = service.findBetween(from, to);

        verify(store).replaceYear(2026, fetched, now);
        assertEquals("기독탄신일", result.getFirst().getName());
    }

    @Test
    void 이미_받은_해는_다시_부르지_않는다() {
        given(years.findById(2026)).willReturn(Optional.of(new SpecialDayYear(2026, now)));

        service.findBetween(from, to);

        verify(source, never()).fetchYear(anyInt());
    }

    @Test
    void 범위가_해를_넘으면_두_해_모두_받는다() {
        given(source.fetchYear(anyInt())).willReturn(List.of());

        service.findBetween(LocalDate.of(2026, 11, 29), LocalDate.of(2027, 1, 2));

        verify(source).fetchYear(2026);
        verify(source).fetchYear(2027);
    }

    @Test
    void 키가_없으면_부르지_않고_가진_데이터로_응답() {
        given(source.isAvailable()).willReturn(false);

        assertEquals(1, service.findBetween(from, to).size());
        verify(source, never()).fetchYear(anyInt());
    }

    @Test
    void API가_실패해도_예외_없이_응답하고_잠시_다시_부르지_않는다() {
        given(source.fetchYear(2026)).willThrow(new SpecialDaySource.SpecialDaySourceException("timeout"));

        assertDoesNotThrow(() -> service.findBetween(from, to));
        service.findBetween(from, to); // 바로 다시: 부르지 않음
        verify(source, times(1)).fetchYear(2026);
        verify(store, never()).replaceYear(anyInt(), any(), any());

        clock.advance(SpecialDayService.RETRY_AFTER.plusSeconds(1)); // 재시도 간격이 지나면 다시
        service.findBetween(from, to);
        verify(source, times(2)).fetchYear(2026);
    }

    @Test
    void 저장이_실패해도_예외_없이_응답() {
        given(source.fetchYear(2026)).willReturn(fetched);
        doThrow(new RuntimeException("db down")).when(store).replaceYear(eq(2026), any(), any());

        assertDoesNotThrow(() -> service.findBetween(from, to));
    }

    /** 시간을 앞으로 돌릴 수 있는 테스트용 시계 */
    static class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) { this.instant = instant; }

        void advance(java.time.Duration d) { instant = instant.plus(d); }

        @Override public ZoneId getZone() { return ZoneOffset.ofHours(9); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }
}
