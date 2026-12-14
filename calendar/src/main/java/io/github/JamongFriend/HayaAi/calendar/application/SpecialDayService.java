package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDay;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayYear;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.SpecialDayRepository;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.SpecialDayYearRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 특일(공휴일, 24절기) 조회. 외부 API(SpecialDaySource)를 DB 캐시 앞에 두는 구조다.
 *
 *   조회 요청 → 범위에 걸친 해마다: 저장된 적 없음 / 오래됨(SpecialDayYear.isStale) 이면 API 에서 받아 DB 에 저장 → DB 에서 읽어 응답
 *
 * 설계 포인트
 *   - 캐시: 한 해치를 한 번 받으면 DB 에 두고 쓴다 (API 일일 호출 한도, 응답 지연을 피함)
 *   - 장애 격리: API 가 실패해도 예외를 밖으로 던지지 않는다. 가진 데이터(없으면 빈 목록)로 응답 → 달력은 늘 뜬다
 *   - 재시도 간격: 실패한 해는 RETRY_AFTER 동안 다시 부르지 않는다 (화면을 넘길 때마다 실패 요청이 쌓이지 않게)
 *   - 동시 요청: 같은 해를 두 번 받지 않도록 갱신 구간을 synchronized 로 묶는다 (개인용 앱, 서버 1대)
 */
@Service
public class SpecialDayService {

    private static final Logger log = LoggerFactory.getLogger(SpecialDayService.class);
    static final Duration RETRY_AFTER = Duration.ofMinutes(10);

    private final SpecialDayRepository holidays;
    private final SpecialDayYearRepository years;
    private final SpecialDayStore store;
    private final SpecialDaySource source;
    private final Clock clock;

    /** 해 → 마지막 실패 시각 (메모리. 앱을 다시 켜면 바로 다시 시도한다) */
    private final Map<Integer, Instant> failedAt = new HashMap<>();

    @Autowired
    public SpecialDayService(SpecialDayRepository holidays, SpecialDayYearRepository years, SpecialDayStore store, SpecialDaySource source) {
        this(holidays, years, store, source, Clock.systemDefaultZone());
    }

    SpecialDayService(SpecialDayRepository holidays, SpecialDayYearRepository years, SpecialDayStore store, SpecialDaySource source, Clock clock) {
        this.holidays = holidays;
        this.years = years;
        this.store = store;
        this.source = source;
        this.clock = clock;
    }

    public List<SpecialDay> findBetween(LocalDate from, LocalDate to) {
        CalendarEntryService.requireRange(from, to);
        for (int year = from.getYear(); year <= to.getYear(); year++) {
            refreshIfNeeded(year);
        }
        return holidays.findByDateBetweenOrderByDateAscIdAsc(from, to);
    }

    private synchronized void refreshIfNeeded(int year) {
        if (!source.isAvailable()) {
            return;
        }
        Optional<SpecialDayYear> saved = years.findById(year);
        if (saved.isPresent() && !saved.get().isStale(clock)) {
            return;
        }
        Instant lastFailure = failedAt.get(year);
        if (lastFailure != null && lastFailure.plus(RETRY_AFTER).isAfter(clock.instant())) {
            return;
        }

        try {
            List<SpecialDaySource.Entry> entries = source.fetchYear(year);
            store.replaceYear(year, entries, clock.instant());
            failedAt.remove(year);
            log.info("{}년 특일 {}개를 받아 저장했습니다", year, entries.size());
        } catch (RuntimeException e) {
            // 받아 오지 못해도 달력은 떠야 한다: 기록만 하고 가진 데이터로 응답
            failedAt.put(year, clock.instant());
            log.warn("{}년 특일을 받아 오지 못했습니다 ({}분 뒤 다시 시도): {}", year, RETRY_AFTER.toMinutes(), e.getMessage());
        }
    }
}
