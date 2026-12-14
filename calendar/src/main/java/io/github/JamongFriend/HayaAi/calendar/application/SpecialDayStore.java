package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDay;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayYear;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.SpecialDayRepository;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.SpecialDayYearRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 받아 온 한 해치 특일(공휴일, 절기)을 DB 에 바꿔 넣는다 (지우기 + 넣기 + 받은 시각 기록을 한 트랜잭션으로).
 *
 * SpecialDayService 와 나눈 이유: 외부 API 호출은 트랜잭션 밖에서 해야 한다 (느린 네트워크 동안 DB 연결을 잡고 있지 않게).
 * 같은 클래스 안에서 @Transactional 메서드를 부르면 프록시를 거치지 않아 트랜잭션이 걸리지 않으므로 빈을 따로 둔다.
 */
@Component
public class SpecialDayStore {

    private final SpecialDayRepository holidays;
    private final SpecialDayYearRepository years;

    public SpecialDayStore(SpecialDayRepository holidays, SpecialDayYearRepository years) {
        this.holidays = holidays;
        this.years = years;
    }

    @Transactional
    public void replaceYear(int year, List<SpecialDaySource.Entry> entries, Instant fetchedAt) {
        holidays.deleteBetween(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        holidays.saveAll(entries.stream()
                .filter(e -> e.date().getYear() == year)
                .map(e -> new SpecialDay(e.date(), e.name(), e.kind()))
                .toList());
        years.save(new SpecialDayYear(year, fetchedAt));
    }
}
