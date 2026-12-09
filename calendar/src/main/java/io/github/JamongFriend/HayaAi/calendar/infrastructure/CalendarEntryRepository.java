package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.domain.CalendarEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * 정렬 규칙: 날짜 → 시각 → 등록 순.
 * 같은 날짜에서는 시각 없는 항목(할 일)이 먼저 온다 (MySQL 은 오름차순에서 NULL 을 앞에 둔다).
 */
public interface CalendarEntryRepository extends JpaRepository<CalendarEntry, Long> {

    /** 기간 조회 (월간 달력 한 화면, 특정일 목록) */
    List<CalendarEntry> findByDateBetweenOrderByDateAscTimeAscIdAsc(LocalDate from, LocalDate to);

    /** 완료하지 않은 항목 (브리핑용) */
    List<CalendarEntry> findByDoneFalseOrderByDateAscTimeAscIdAsc();
}
