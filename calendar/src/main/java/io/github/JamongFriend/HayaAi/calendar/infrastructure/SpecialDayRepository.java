package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface SpecialDayRepository extends JpaRepository<SpecialDay, Long> {

    List<SpecialDay> findByDateBetweenOrderByDateAscIdAsc(LocalDate from, LocalDate to);

    /** 한 해치를 다시 받기 전에 지운다. 행마다 select 후 delete 하지 않도록 쿼리 한 번으로 */
    @Modifying
    @Query("delete from SpecialDay h where h.date between :from and :to")
    void deleteBetween(LocalDate from, LocalDate to);
}
