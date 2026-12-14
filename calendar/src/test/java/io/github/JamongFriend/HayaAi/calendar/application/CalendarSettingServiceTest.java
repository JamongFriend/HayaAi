package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.setting.CalendarSetting;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CalendarStyle;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.DisplayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.LayoutOptions;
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
    void 바꾼_설정을_하나뿐인_행에_저장한다() {
        CalendarSetting changed = CalendarSetting.defaults();
        changed.changeLayout(new LayoutOptions(CalendarStyle.FULL_MONTH, 5, 0));

        CalendarSetting saved = service.update(changed);

        assertEquals(CalendarStyle.FULL_MONTH, saved.getLayout().style());
        assertEquals(CalendarSetting.SINGLETON_ID, saved.getId());
        verify(repository).save(changed);
    }

    @Test
    void 되돌리면_저장된_행을_지우고_기본값을_돌려준다() {
        assertEquals(LayoutOptions.defaults(), service.reset().getLayout());
        verify(repository).deleteById(CalendarSetting.SINGLETON_ID);
    }
}
