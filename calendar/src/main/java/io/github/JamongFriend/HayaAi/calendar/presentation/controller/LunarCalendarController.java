package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.LunarCalendarService;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.LunarDateResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 음력. GET /api/lunar-dates?from=2026-11-29&to=2027-01-02 → 날짜마다 하나씩
 *
 * 화면(브라우저)에서도 음력을 계산할 수 있지만 서버에 둔 이유: 음력 반복 일정, 비서의 브리핑 등 서버도 같은 계산이 필요해서
 * 기준을 한 곳으로 모은다.
 */
@RestController
@RequestMapping("/api/lunar-dates")
public class LunarCalendarController {

    private final LunarCalendarService service;

    public LunarCalendarController(LunarCalendarService service) {
        this.service = service;
    }

    @GetMapping
    public List<LunarDateResponse> list(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.between(from, to).entrySet().stream()
                .map(e -> LunarDateResponse.of(e.getKey(), e.getValue()))
                .toList();
    }
}
