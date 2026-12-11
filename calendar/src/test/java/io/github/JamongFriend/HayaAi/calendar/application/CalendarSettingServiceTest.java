package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.CalendarSetting;
import io.github.JamongFriend.HayaAi.calendar.domain.CalendarStyle;
import io.github.JamongFriend.HayaAi.calendar.domain.DisplayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.HolidayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.LayoutOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.LunarOptions;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarSettingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/** 설정 읽기/저장/초기화 (저장소는 mock → DB 없이) */
class CalendarSettingServiceTest {

    private CalendarSettingRepository repository;
    private CalendarSettingService service;

    @BeforeEach
    void setUp() {
        repository = mock(CalendarSettingRepository.class);
        service = new CalendarSettingService(repository);
        given(repository.save(any())).willAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 저장된_설정이_없으면_기본값이고_행을_만들지_않는다() {
        given(repository.findById(CalendarSetting.SINGLETON_ID)).willReturn(Optional.empty());

        assertEquals(LayoutOptions.defaults(), service.get().getLayout());
        assertEquals(DisplayOptions.defaults(), service.get().getDisplay());
        verify(repository, never()).save(any());
    }

    @Test
    void 바꾼_설정을_저장한다() {
        given(repository.findById(CalendarSetting.SINGLETON_ID)).willReturn(Optional.empty());
        LayoutOptions full = new LayoutOptions(CalendarStyle.FULL_MONTH, 5, 0);
        DisplayOptions display = new DisplayOptions(false, true, true, true, 50);

        CalendarSetting saved = service.update(full, display, new HolidayOptions(false), new LunarOptions(true, false));

        assertEquals(full, saved.getLayout());
        assertEquals(display, saved.getDisplay());
        assertFalse(saved.getHoliday().showHolidays());
        assertEquals(new LunarOptions(true, false), saved.getLunar());
        assertEquals(CalendarSetting.SINGLETON_ID, saved.getId());
        verify(repository).save(saved);
    }

    @Test
    void 되돌리면_저장된_행을_지우고_기본값을_돌려준다() {
        assertEquals(LayoutOptions.defaults(), service.reset().getLayout());
        verify(repository).deleteById(CalendarSetting.SINGLETON_ID);
    }
}
