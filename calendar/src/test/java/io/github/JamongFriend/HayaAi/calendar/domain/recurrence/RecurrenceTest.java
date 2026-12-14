package io.github.JamongFriend.HayaAi.calendar.domain.recurrence;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** 반복 날짜 계산과 "어디까지 만들었는지" 규칙 */
class RecurrenceTest {

    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);

    private static Recurrence rule(LocalDate first, RecurrenceFrequency frequency, RecurrenceEnd end) {
        return new Recurrence(first, frequency, end, "알바", null);
    }

    private static List<LocalDate> dates(String... iso) {
        return Stream.of(iso).map(LocalDate::parse).toList();
    }

    @Test
    void 매주는_같은_요일이고_첫날은_이미_있으므로_만들지_않는다() {
        Recurrence weekly = rule(FRIDAY, RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER);
        assertEquals(dates("2026-12-18", "2026-12-25", "2027-01-01"), weekly.takeDatesThrough(LocalDate.of(2027, 1, 7)));
    }

    @Test
    void 이미_만든_날은_다시_만들지_않고_이어서_만든다() {
        Recurrence weekly = rule(FRIDAY, RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER);
        weekly.takeDatesThrough(LocalDate.of(2026, 12, 20));

        assertEquals(List.of(), weekly.takeDatesThrough(LocalDate.of(2026, 12, 20)));
        assertEquals(dates("2026-12-25"), weekly.takeDatesThrough(LocalDate.of(2026, 12, 31)));
    }

    @Test
    void 매월_31일은_없는_달엔_말일이고_다음_달에_31일로_돌아온다() {
        Recurrence monthly = rule(LocalDate.of(2027, 1, 31), RecurrenceFrequency.MONTHLY, RecurrenceEnd.NEVER);
        assertEquals(dates("2027-02-28", "2027-03-31", "2027-04-30"), monthly.takeDatesThrough(LocalDate.of(2027, 5, 1)));
    }

    @Test
    void 매월_31일_반복을_2월에서_고쳐도_31일이_유지된다() {
        Recurrence monthly = rule(LocalDate.of(2027, 1, 31), RecurrenceFrequency.MONTHLY, RecurrenceEnd.NEVER);
        monthly.takeDatesThrough(LocalDate.of(2027, 2, 28));

        assertFalse(monthly.reschedule(LocalDate.of(2027, 2, 28), RecurrenceFrequency.MONTHLY, new RecurrenceEnd(2, null)));
        assertEquals(LocalDate.of(2027, 3, 31), monthly.getLastDate());   // 2월을 1번째로 세어 2번
    }

    @Test
    void 윤년_2월_29일은_평년에_28일() {
        Recurrence yearly = rule(LocalDate.of(2028, 2, 29), RecurrenceFrequency.YEARLY, new RecurrenceEnd(5, null));
        assertEquals(dates("2029-02-28", "2030-02-28", "2031-02-28", "2032-02-29"), yearly.takeDatesThrough(LocalDate.of(2040, 1, 1)));
    }

    @Test
    void 음력은_해마다_같은_음력_날짜() {
        // 설날(음력 1월 1일)
        Recurrence lunar = rule(LocalDate.of(2026, 2, 17), RecurrenceFrequency.LUNAR_YEARLY, RecurrenceEnd.NEVER);
        assertEquals(dates("2027-02-07", "2028-01-27", "2029-02-13"), lunar.takeDatesThrough(LocalDate.of(2029, 12, 31)));
    }

    @Test
    void 횟수는_첫날을_포함해서_센다() {
        Recurrence daily = rule(FRIDAY, RecurrenceFrequency.DAILY, new RecurrenceEnd(3, null));
        assertEquals(dates("2026-12-12", "2026-12-13"), daily.takeDatesThrough(LocalDate.of(2027, 1, 1)));
    }

    @Test
    void 끝을_앞당겼다가_늘리면_그_뒤를_다시_만든다() {
        Recurrence weekly = rule(FRIDAY, RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER);
        weekly.takeDatesThrough(LocalDate.of(2027, 1, 1));

        weekly.reschedule(FRIDAY, RecurrenceFrequency.WEEKLY, new RecurrenceEnd(null, LocalDate.of(2026, 12, 20)));
        assertEquals(List.of(), weekly.takeDatesThrough(LocalDate.of(2027, 1, 1)));

        weekly.reschedule(FRIDAY, RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER);
        assertEquals(dates("2026-12-25", "2027-01-01"), weekly.takeDatesThrough(LocalDate.of(2027, 1, 1)));
    }

    @Test
    void 주기를_바꾸면_그날을_기준으로_다시_잡는다() {
        Recurrence rule = rule(FRIDAY, RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER);
        rule.takeDatesThrough(LocalDate.of(2027, 1, 31));

        assertTrue(rule.reschedule(LocalDate.of(2026, 12, 18), RecurrenceFrequency.MONTHLY, RecurrenceEnd.NEVER));
        assertEquals(dates("2027-01-18"), rule.takeDatesThrough(LocalDate.of(2027, 1, 31)));
    }

    @Test
    void 잘못된_입력은_거절한다() {
        assertThrows(IllegalArgumentException.class, () -> rule(FRIDAY, null, RecurrenceEnd.NEVER));
        assertThrows(IllegalArgumentException.class, () -> rule(FRIDAY, RecurrenceFrequency.DAILY, new RecurrenceEnd(null, FRIDAY.minusDays(1))));
        assertThrows(IllegalArgumentException.class, () -> new RecurrenceEnd(0, null));
        assertThrows(IllegalArgumentException.class, () -> new RecurrenceEnd(Recurrence.MAX_COUNT + 1, null));
        assertThrows(IllegalArgumentException.class, () -> new RecurrenceEnd(3, FRIDAY));
    }
}
