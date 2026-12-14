package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/**
 * 서비스 단위 테스트: 저장소는 가짜(mock)로 두고 replaceDay 의 판단(추가/수정/삭제/순서)만 확인한다 → DB 없이 실행.
 * 트랜잭션 롤백 자체는 스프링이 하므로 여기서는 "잘못된 줄이면 예외를 던진다"까지만 본다.
 */
class CalendarEntryServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 16);

    private CalendarEntryRepository repository;
    private CalendarEntryService service;

    @BeforeEach
    void setUp() {
        repository = mock(CalendarEntryRepository.class);
        service = new CalendarEntryService(repository, mock(RecurrenceService.class));
        given(repository.saveAll(any())).willAnswer(invocation -> invocation.getArgument(0));
    }

    private static CalendarEntry saved(Long id, String content, int position) {
        CalendarEntry entry = new CalendarEntry(DAY, content, position);
        ReflectionTestUtils.setField(entry, "id", id);
        return entry;
    }

    @Test
    void 하루_목록을_통째로_저장하면_추가_수정_삭제와_순서가_한_번에_반영된다() {
        CalendarEntry movie = saved(1L, "어벤져스 개봉일", 1);
        CalendarEntry gym = saved(2L, "운동", 2);
        CalendarEntry removed = saved(3L, "지울 줄", 3);
        given(repository.findByDateOrderByPositionAscIdAsc(DAY)).willReturn(List.of(movie, gym, removed));

        List<CalendarEntry> result = service.replaceDay(DAY, List.of(
                new DayEntryLine(null, "알바 (17:30 - 20:30)", false, null),   // 새 줄을 맨 위에
                new DayEntryLine(1L, "어벤져스 둠스데이 개봉일", true, null),   // 내용 수정 + 완료
                new DayEntryLine(2L, "운동", false, null)));                   // 그대로, 순서만 밀림

        assertEquals(3, result.size());
        assertEquals("알바 (17:30 - 20:30)", result.get(0).getContent());
        assertEquals(LocalTime.of(17, 30), result.get(0).getTime());
        assertEquals(List.of(1, 2, 3), result.stream().map(CalendarEntry::getPosition).toList());
        assertEquals("어벤져스 둠스데이 개봉일", movie.getContent());
        assertTrue(movie.isDone());
        verify(repository).delete(removed);
        verify(repository, never()).delete(movie);
    }

    @Test
    void 줄의_글자색도_저장한다() {
        CalendarEntry gym = saved(1L, "운동", 1);
        given(repository.findByDateOrderByPositionAscIdAsc(DAY)).willReturn(List.of(gym));

        service.replaceDay(DAY, List.of(new DayEntryLine(1L, "운동", false, "#7CB342")));
        assertEquals("#7cb342", gym.getColor());

        service.replaceDay(DAY, List.of(new DayEntryLine(1L, "운동", false, null)));
        assertNull(gym.getColor());   // 기본색으로 되돌리기
    }

    @Test
    void 빈_목록이면_그날_항목을_모두_지운다() {
        CalendarEntry only = saved(1L, "운동", 1);
        given(repository.findByDateOrderByPositionAscIdAsc(DAY)).willReturn(List.of(only));

        assertTrue(service.replaceDay(DAY, List.of()).isEmpty());
        verify(repository).delete(only);
    }

    @Test
    void 다른_날짜의_id_는_거절한다() {
        given(repository.findByDateOrderByPositionAscIdAsc(DAY)).willReturn(List.of());

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.replaceDay(DAY, List.of(new DayEntryLine(99L, "남의 항목", false, null))));
        assertTrue(e.getMessage().contains("99"));
        verify(repository, never()).saveAll(any());
    }

    @Test
    void 같은_id_가_두_번_오면_거절한다() {
        given(repository.findByDateOrderByPositionAscIdAsc(DAY)).willReturn(List.of(saved(1L, "운동", 1)));

        assertThrows(IllegalArgumentException.class, () -> service.replaceDay(DAY, List.of(
                new DayEntryLine(1L, "운동", false, null),
                new DayEntryLine(1L, "운동 복사", false, null))));
    }

    @Test
    void 빈_줄이_있으면_거절한다() {
        given(repository.findByDateOrderByPositionAscIdAsc(DAY)).willReturn(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> service.replaceDay(DAY, List.of(new DayEntryLine(null, "  ", false, null))));
    }

    @Test
    void 줄_수가_너무_많으면_거절한다() {
        List<DayEntryLine> tooMany = java.util.stream.IntStream.rangeClosed(1, CalendarEntryService.MAX_ENTRIES_PER_DAY + 1)
                .mapToObj(i -> new DayEntryLine(null, "할 일 " + i, false, null))
                .toList();

        assertThrows(IllegalArgumentException.class, () -> service.replaceDay(DAY, tooMany));
    }

    @Test
    void 한_개_추가는_그날_목록_끝에_붙는다() {
        given(repository.findFirstByDateOrderByPositionDesc(DAY)).willReturn(Optional.of(saved(5L, "마지막", 4)));
        given(repository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

        CalendarEntry added = service.add(DAY, "팀 회의 (15:00)");

        assertEquals(5, added.getPosition());
    }

    @Test
    void 빈_날에_추가하면_1번이다() {
        given(repository.findFirstByDateOrderByPositionDesc(DAY)).willReturn(Optional.empty());
        given(repository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

        assertEquals(1, service.add(DAY, "운동").getPosition());
    }
}
