package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 정렬 규칙: 날짜 → 사용자가 적은 순서(position) → 등록 순(id, 순서가 같을 때를 대비한 보조 기준).
 * 시각순으로 정렬하지 않는다: 사용자가 적은 줄 순서를 그대로 보여 준다.
 */
public interface CalendarEntryRepository extends JpaRepository<CalendarEntry, Long> {

    /** 기간 조회 (월간 달력 한 화면) */
    List<CalendarEntry> findByDateBetweenOrderByDateAscPositionAscIdAsc(LocalDate from, LocalDate to);

    /** 하루 목록 (팝업 편집, 특정일 조회) */
    List<CalendarEntry> findByDateOrderByPositionAscIdAsc(LocalDate date);

    /** 그날의 마지막 항목. 새 항목을 목록 끝에 붙일 때 다음 순서를 구한다 */
    Optional<CalendarEntry> findFirstByDateOrderByPositionDesc(LocalDate date);

    /** 완료하지 않은 항목 (브리핑용). 반복 항목은 앞으로 1년치가 미리 만들어져 있어서 today 까지만 */
    @Query("""
            select e from CalendarEntry e
            where e.done = false and (e.recurrenceId is null or e.date <= :today)
            order by e.date, e.position, e.id""")
    List<CalendarEntry> findPending(LocalDate today);

    /** 한 반복 규칙의 항목 중 date 이후(당일 포함) 완료하지 않은 첫 항목 */
    Optional<CalendarEntry> findFirstByRecurrenceIdAndDoneFalseAndDateGreaterThanEqualOrderByDateAscIdAsc(Long recurrenceId, LocalDate date);

    /** 한 반복 규칙의 항목 중 date 다음 날부터 */
    List<CalendarEntry> findByRecurrenceIdAndDateAfter(Long recurrenceId, LocalDate date);
}
