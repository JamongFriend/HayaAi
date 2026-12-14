package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.day.CalendarDay;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarDayRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/** 하루 저장(배경색 + 목록) 판단 로직. 저장소와 항목 서비스는 가짜(mock) → DB 없이 실행 */
class CalendarDayServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 11);

    private CalendarEntryService entryService;
    private CalendarDayRepository dayRepository;
    private CalendarDayService service;

    @BeforeEach
    void setUp() {
        entryService = mock(CalendarEntryService.class);
        dayRepository = mock(CalendarDayRepository.class);
        service = new CalendarDayService(entryService, dayRepository);
        given(entryService.replaceDay(any(), any())).willReturn(List.of());
    }

    @Test
    void 처음_배경색을_칠하면_날짜_행을_만든다() {
        given(dayRepository.findById(DAY)).willReturn(Optional.empty());

        DaySnapshot saved = service.saveDay(DAY, "#FFE0CC", List.of());

        ArgumentCaptor<CalendarDay> captor = ArgumentCaptor.forClass(CalendarDay.class);
        verify(dayRepository).save(captor.capture());
        assertEquals("#ffe0cc", captor.getValue().getBackgroundColor());
        assertEquals("#ffe0cc", saved.backgroundColor());
    }

    @Test
    void 이미_칠한_날은_색만_바꾼다() {
        CalendarDay day = new CalendarDay(DAY, "#ffe0cc");
        given(dayRepository.findById(DAY)).willReturn(Optional.of(day));

        service.saveDay(DAY, "#dbeafe", List.of());

        assertEquals("#dbeafe", day.getBackgroundColor());   // 변경 감지로 저장됨
        verify(dayRepository, never()).save(any());
        verify(dayRepository, never()).delete(any());
    }

    @Test
    void 배경색을_지우면_날짜_행도_지운다() {
        CalendarDay day = new CalendarDay(DAY, "#ffe0cc");
        given(dayRepository.findById(DAY)).willReturn(Optional.of(day));

        DaySnapshot saved = service.saveDay(DAY, null, List.of());

        verify(dayRepository).delete(day);
        assertNull(saved.backgroundColor());
    }

    @Test
    void 꾸밈_없는_날은_행을_만들지_않는다() {
        given(dayRepository.findById(DAY)).willReturn(Optional.empty());

        service.saveDay(DAY, null, List.of());

        verify(dayRepository, never()).save(any());
    }

    @Test
    void 목록은_항목_서비스에_그대로_맡긴다() {
        given(dayRepository.findById(DAY)).willReturn(Optional.empty());
        List<DayEntryLine> lines = List.of(new DayEntryLine(null, "운동", false, "#7cb342"));

        service.saveDay(DAY, null, lines);

        verify(entryService).replaceDay(DAY, lines);
    }

    @Test
    void 배경색이_잘못되면_항목을_건드리기_전에_거절한다() {
        assertThrows(IllegalArgumentException.class, () -> service.saveDay(DAY, "orange", List.of()));

        verify(entryService, never()).replaceDay(any(), any());
    }
}
