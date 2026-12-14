package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.Recurrence;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceEnd;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceFrequency;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarEntryRepository;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.RecurrenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/** 반복 걸기 / 이후 모두 바꾸기 / 끝내기 판단. 저장소는 mock, 오늘은 2026-12-14 로 고정 */
class RecurrenceServiceTest {

    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);
    private static final Long RULE_ID = 7L;

    private RecurrenceRepository recurrences;
    private CalendarEntryRepository entries;
    private RecurrenceService service;

    @BeforeEach
    void setUp() {
        recurrences = mock(RecurrenceRepository.class);
        entries = mock(CalendarEntryRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-14T03:00:00Z"), ZoneId.of("Asia/Seoul"));
        service = new RecurrenceService(recurrences, entries, clock);
        given(recurrences.save(any())).willAnswer(invocation -> withId(invocation.getArgument(0)));
    }

    private static Recurrence withId(Recurrence rule) {
        ReflectionTestUtils.setField(rule, "id", RULE_ID);
        return rule;
    }

    private CalendarEntry entry(long id, LocalDate date, Long recurrenceId) {
        CalendarEntry entry = new CalendarEntry(date, "알바", 1);
        ReflectionTestUtils.setField(entry, "id", id);
        entry.joinRecurrence(recurrenceId);
        given(entries.findById(id)).willReturn(Optional.of(entry));
        return entry;
    }

    /** 12/11(금)부터 매주, 1년치를 이미 만든 규칙 */
    private Recurrence weeklyRule() {
        Recurrence rule = withId(new Recurrence(FRIDAY, RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER, "알바", null));
        rule.takeDatesThrough(LocalDate.of(2027, 12, 31));
        given(recurrences.findByIdForUpdate(RULE_ID)).willReturn(Optional.of(rule));
        return rule;
    }

    @SuppressWarnings("unchecked")
    private List<CalendarEntry> generated() {
        ArgumentCaptor<List<CalendarEntry>> captor = ArgumentCaptor.forClass(List.class);
        verify(entries).saveAll(captor.capture());
        return captor.getValue();
    }

    private static RecurrenceCommand command(String content, RecurrenceFrequency frequency, RecurrenceEnd end) {
        return new RecurrenceCommand(content, "#ff8a8a", frequency, end);
    }

    @Test
    void 반복을_걸면_그_항목은_첫_회가_되고_1년치를_만든다() {
        CalendarEntry first = entry(1L, FRIDAY, null);

        service.repeat(1L, command("알바 (17:30)", RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER));

        assertEquals(RULE_ID, first.getRecurrenceId());
        List<CalendarEntry> made = generated();
        assertEquals(52, made.size());
        assertEquals(LocalDate.of(2026, 12, 18), made.getFirst().getDate());
        assertEquals(LocalDate.of(2027, 12, 10), made.getLast().getDate());
        for (CalendarEntry e : made) {
            assertEquals(RULE_ID, e.getRecurrenceId());
            assertEquals("알바 (17:30)", e.getContent());
            assertEquals("#ff8a8a", e.getColor());
            assertTrue(e.hasTime());
            assertFalse(e.isDone());
        }
    }

    @Test
    void 주기가_같으면_이후_항목의_내용만_바꾸고_완료는_지킨다() {
        weeklyRule();
        entry(2L, LocalDate.of(2026, 12, 18), RULE_ID);
        CalendarEntry next = entry(3L, LocalDate.of(2026, 12, 25), RULE_ID);
        next.complete();
        given(entries.findByRecurrenceIdAndDateAfter(RULE_ID, LocalDate.of(2026, 12, 18))).willReturn(List.of(next));

        service.repeat(2L, command("알바 (18:00)", RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER));

        assertEquals("알바 (18:00)", next.getContent());
        assertTrue(next.isDone());
        verify(entries, never()).delete(any());
        verify(entries, never()).saveAll(any());   // 하루만 지워 둔 날이 되살아나지 않는다
    }

    @Test
    void 끝나는_날을_앞당기면_그_뒤는_지운다() {
        weeklyRule();
        entry(2L, LocalDate.of(2026, 12, 18), RULE_ID);
        CalendarEntry kept = entry(3L, LocalDate.of(2026, 12, 25), RULE_ID);
        CalendarEntry removed = entry(4L, LocalDate.of(2027, 1, 1), RULE_ID);
        given(entries.findByRecurrenceIdAndDateAfter(eq(RULE_ID), any())).willReturn(List.of(kept, removed));

        service.repeat(2L, command("알바", RecurrenceFrequency.WEEKLY, new RecurrenceEnd(2, null)));

        verify(entries).delete(removed);
        verify(entries, never()).delete(kept);
    }

    @Test
    void 주기를_바꾸면_이후를_다시_만들되_완료한_기록은_남긴다() {
        weeklyRule();
        entry(2L, FRIDAY, RULE_ID);
        CalendarEntry done = entry(3L, LocalDate.of(2026, 12, 18), RULE_ID);
        done.complete();
        CalendarEntry open = entry(4L, LocalDate.of(2026, 12, 25), RULE_ID);
        given(entries.findByRecurrenceIdAndDateAfter(eq(RULE_ID), any())).willReturn(List.of(done, open));

        service.repeat(2L, command("알바", RecurrenceFrequency.DAILY, new RecurrenceEnd(null, LocalDate.of(2026, 12, 19))));

        verify(entries).delete(open);
        verify(entries, never()).delete(done);
        assertTrue(generated().stream().noneMatch(e -> e.getDate().equals(done.getDate())));   // 같은 날 두 개가 되지 않게
    }

    @Test
    void 끝내면_그날부터_지우고_더_만들지_않는다() {
        Recurrence rule = weeklyRule();
        CalendarEntry from = entry(2L, LocalDate.of(2026, 12, 18), RULE_ID);
        given(entries.findByRecurrenceIdAndDateAfter(RULE_ID, LocalDate.of(2026, 12, 17))).willReturn(List.of(from));

        assertTrue(service.stopFrom(2L));

        verify(entries).deleteAll(List.of(from));
        assertEquals(List.of(), rule.takeDatesThrough(LocalDate.of(2030, 1, 1)));
    }

    @Test
    void 반복_항목이_아니면_끝낼_수_없다() {
        entry(1L, FRIDAY, null);
        assertThrows(IllegalArgumentException.class, () -> service.stopFrom(1L));
    }

    @Test
    void 아주_먼_미래를_조회해도_5년_뒤까지만_만든다() {
        service.generateThrough(LocalDate.of(9999, 12, 31));
        verify(recurrences).existsToGenerate(LocalDate.of(2031, 12, 14));
    }

    @Test
    void 시작_날짜로_만들면_첫_항목과_1년치가_생긴다() {
        given(entries.save(any())).willAnswer(invocation -> invocation.getArgument(0));
        LocalDate start = LocalDate.of(2026, 12, 18);

        CalendarEntry first = service.create(start, command("알바", RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER));

        assertEquals(start, first.getDate());
        assertEquals(RULE_ID, first.getRecurrenceId());
        assertEquals("#ff8a8a", first.getColor());
        assertEquals(LocalDate.of(2026, 12, 25), generated().getFirst().getDate());
    }

    @Test
    void 지난_날짜나_빈_날짜로는_만들_수_없다() {
        RecurrenceCommand daily = command("알바", RecurrenceFrequency.DAILY, RecurrenceEnd.NEVER);
        assertThrows(IllegalArgumentException.class, () -> service.create(LocalDate.of(2026, 12, 13), daily));
        assertThrows(IllegalArgumentException.class, () -> service.create(null, daily));
    }

    @Test
    void 목록은_다음_날짜_순이고_남은_일정이_없으면_빠진다() {
        Recurrence weekly = weeklyRule();
        Recurrence yearly = new Recurrence(LocalDate.of(2025, 12, 1), RecurrenceFrequency.YEARLY, RecurrenceEnd.NEVER, "기념일", null);
        ReflectionTestUtils.setField(yearly, "id", 8L);
        yearly.takeDatesThrough(LocalDate.of(2026, 12, 1));
        Recurrence finished = new Recurrence(FRIDAY, RecurrenceFrequency.WEEKLY,
                new RecurrenceEnd(null, LocalDate.of(2026, 12, 15)), "끝남", null);
        ReflectionTestUtils.setField(finished, "id", 9L);
        given(recurrences.findActiveForUpdate(LocalDate.of(2026, 12, 14))).willReturn(List.of(yearly, finished, weekly));

        CalendarEntry nextWeekly = entry(1L, LocalDate.of(2026, 12, 18), RULE_ID);
        CalendarEntry nextYearly = entry(2L, LocalDate.of(2027, 12, 1), 8L);
        given(entries.findFirstByRecurrenceIdAndDoneFalseAndDateGreaterThanEqualOrderByDateAscIdAsc(eq(RULE_ID), any()))
                .willReturn(Optional.of(nextWeekly));
        given(entries.findFirstByRecurrenceIdAndDoneFalseAndDateGreaterThanEqualOrderByDateAscIdAsc(eq(8L), any()))
                .willReturn(Optional.empty(), Optional.of(nextYearly));   // 처음엔 없다가 만든 뒤 찾는다

        List<UpcomingRecurrence> upcoming = service.findUpcoming();

        assertEquals(List.of(weekly, yearly), upcoming.stream().map(UpcomingRecurrence::rule).toList());
        assertEquals(List.of(LocalDate.of(2027, 12, 1)), generated().stream().map(CalendarEntry::getDate).toList());
    }
}
