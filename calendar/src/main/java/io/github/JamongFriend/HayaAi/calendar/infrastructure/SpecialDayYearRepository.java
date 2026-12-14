package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayYear;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialDayYearRepository extends JpaRepository<SpecialDayYear, Integer> {
}
