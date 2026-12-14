package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.domain.day.CalendarDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

/** 날짜 칸 꾸밈(배경색). 기본키가 날짜다 */
public interface CalendarDayRepository extends JpaRepository<CalendarDay, LocalDate> {

    /** 기간 안의 꾸민 날짜들 (월간 달력 한 화면). 꾸밈 없는 날은 행이 없으므로 결과에도 없다 */
    List<CalendarDay> findByDateBetweenOrderByDateAsc(LocalDate from, LocalDate to);
}
