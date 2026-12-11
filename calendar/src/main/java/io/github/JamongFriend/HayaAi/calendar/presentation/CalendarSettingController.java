package io.github.JamongFriend.HayaAi.calendar.presentation;

import io.github.JamongFriend.HayaAi.calendar.application.CalendarSettingService;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.CalendarSettingDto;
import org.springframework.web.bind.annotation.*;

/**
 * 캘린더 설정 API. 설정 창이 쓴다.
 *
 * GET    /api/calendar-settings   현재 설정 (저장된 게 없으면 기본값)
 * PUT    /api/calendar-settings   설정 전체 저장 → 저장된 설정
 * DELETE /api/calendar-settings   기본값으로 되돌리기 → 기본값
 *
 * PUT 으로 전체를 보내는 이유: 설정 창은 늘 전체 설정을 들고 있고, 항목이 몇 개 안 돼서 일부만 보내는(PATCH) 이점이 작다.
 * 되돌리기를 DELETE 로 둔 이유: 서버에서는 "저장된 설정을 지우면 기본값"이라 실제 동작과 같다.
 *
 * 개인용 앱이라 사용자 구분 없이 설정은 하나다. 잘못된 값은 도메인 검증 → 400 (CalendarApiExceptionHandler)
 */
@RestController
@RequestMapping("/api/calendar-settings")
public class CalendarSettingController {

    private final CalendarSettingService service;

    public CalendarSettingController(CalendarSettingService service) {
        this.service = service;
    }

    @GetMapping
    public CalendarSettingDto get() {
        return CalendarSettingDto.from(service.get());
    }

    @PutMapping
    public CalendarSettingDto update(@RequestBody CalendarSettingDto request) {
        return CalendarSettingDto.from(service.update(request.toLayoutOptions(), request.toDisplayOptions(), request.toHolidayOptions(), request.toLunarOptions()));
    }

    @DeleteMapping
    public CalendarSettingDto reset() {
        return CalendarSettingDto.from(service.reset());
    }
}
