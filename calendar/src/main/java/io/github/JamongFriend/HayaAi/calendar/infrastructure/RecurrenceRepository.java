package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.Recurrence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurrenceRepository extends JpaRepository<Recurrence, Long> {

    /** through 까지 아직 항목을 다 만들지 않은 규칙이 있는지. 달력을 볼 때마다 부르므로 잠그지 않고 먼저 확인한다 */
    @Query("""
            select count(r) > 0 from Recurrence r
            where r.generatedUntil < :through and (r.lastDate is null or r.lastDate > r.generatedUntil)""")
    boolean existsToGenerate(LocalDate through);

    /** 위와 같은 조건의 규칙을 잠그고 읽는다 (select ... for update) → 동시에 온 요청이 같은 항목을 두 번 만들지 않는다 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from Recurrence r
            where r.generatedUntil < :through and (r.lastDate is null or r.lastDate > r.generatedUntil)""")
    List<Recurrence> findToGenerateForUpdate(LocalDate through);

    /** date 이후에도 반복하는 규칙. 다음 항목이 없으면 이어서 만들기 때문에 잠그고 읽는다 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Recurrence r where r.lastDate is null or r.lastDate >= :date")
    List<Recurrence> findActiveForUpdate(LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Recurrence r where r.id = :id")
    Optional<Recurrence> findByIdForUpdate(Long id);
}
