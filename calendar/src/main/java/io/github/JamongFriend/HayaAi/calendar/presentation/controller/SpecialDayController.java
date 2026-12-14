package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.SpecialDayService;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.SpecialDayResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 특일 (대한민국 공휴일, 24절기). GET /api/special-days?from=2026-11-29&to=2027-01-02
 * → [{ "date": "2026-12-07", "name": "대설", "kind": "SOLAR_TERM" }, { ..., "kind": "HOLIDAY" }]
 *
 * 종류를 모두 돌려주고 무엇을 보여 줄지는 화면이 설정에 따라 고른다.
 * 출처 API 가 꺼져 있거나 실패해도 오류가 아니라 가진 만큼(없으면 빈 목록) 돌려준다 → 달력 화면은 특일 없이도 뜬다.
 */
@RestController
@RequestMapping("/api/special-days")
public class SpecialDayController {

    private final SpecialDayService service;

    public SpecialDayController(SpecialDayService service) {
        this.service = service;
    }

    @GetMapping
    public List<SpecialDayResponse> list(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findBetween(from, to).stream().map(SpecialDayResponse::from).toList();
    }
}
