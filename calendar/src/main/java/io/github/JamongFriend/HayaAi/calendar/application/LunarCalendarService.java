package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.lunar.LunarDate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** 기간의 날짜별 음력. 계산만 하고 DB 는 쓰지 않는다 */
@Service
public class LunarCalendarService {

    /** 양력 날짜 → 음력 (날짜 순서 유지) */
    public Map<LocalDate, LunarDate> between(LocalDate from, LocalDate to) {
        CalendarEntryService.requireRange(from, to);
        Map<LocalDate, LunarDate> result = new LinkedHashMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            result.put(d, LunarDate.of(d));
        }
        return result;
    }
}
