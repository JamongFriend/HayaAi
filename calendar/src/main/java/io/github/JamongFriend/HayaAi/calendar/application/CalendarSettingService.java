package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.CalendarSetting;
import io.github.JamongFriend.HayaAi.calendar.domain.DisplayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.HolidayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.LunarOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.LayoutOptions;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 캘린더 설정 읽기/저장/초기화.
 *
 * 저장된 행이 없으면 기본값을 돌려준다. 읽기만 했을 때는 행을 만들지 않는다
 * → 사용자가 한 번도 바꾸지 않은 상태와 "기본값으로 되돌리기"한 상태가 같다 (행 없음 = 기본값).
 */
@Service
@Transactional(readOnly = true)
public class CalendarSettingService {

    private final CalendarSettingRepository repository;

    public CalendarSettingService(CalendarSettingRepository repository) {
        this.repository = repository;
    }

    public CalendarSetting get() {
        return repository.findById(CalendarSetting.SINGLETON_ID).orElseGet(CalendarSetting::defaults);
    }

    /** 설정 전체를 바꾼다. 묶음이 늘어나면 매개변수도 늘어난다 */
    @Transactional
    public CalendarSetting update(LayoutOptions layout, DisplayOptions display, HolidayOptions holiday, LunarOptions lunar) {
        CalendarSetting setting = get();
        setting.changeLayout(layout);
        setting.changeDisplay(display);
        setting.changeHoliday(holiday);
        setting.changeLunar(lunar);
        // 처음 저장이면 insert, 이미 있으면 update (id 를 직접 정하는 엔티티라 save 가 merge 로 처리)
        return repository.save(setting);
    }

    /** 기본값으로 되돌리기: 저장된 행을 지운다 */
    @Transactional
    public CalendarSetting reset() {
        repository.deleteById(CalendarSetting.SINGLETON_ID);
        return CalendarSetting.defaults();
    }
}
