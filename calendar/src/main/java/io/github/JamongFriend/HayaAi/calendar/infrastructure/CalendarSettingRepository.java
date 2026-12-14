package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.domain.setting.CalendarSetting;
import org.springframework.data.jpa.repository.JpaRepository;

/** 캘린더 설정. 행은 하나뿐 (id = CalendarSetting.SINGLETON_ID) */
public interface CalendarSettingRepository extends JpaRepository<CalendarSetting, Long> {
}
