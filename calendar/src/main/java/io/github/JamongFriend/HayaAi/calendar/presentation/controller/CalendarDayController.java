package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.CalendarDayService;
import io.github.JamongFriend.HayaAi.calendar.application.DayEntryLine;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.DayEntryLineRequest;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.DayRequest;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.DayResponse;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.DayStyleResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 하루 단위 API. 날짜 칸을 더블클릭해서 여는 팝업 편집기가 쓴다.
 *
 * GET /api/days?from=2026-12-01&to=2026-12-31   꾸민 날짜들 (배경색) → 월간 달력
 * GET /api/days/2026-12-16                      하루 (배경색 + 그날 목록)
 * PUT /api/days/2026-12-16                      하루를 통째로 저장 → 저장 후 하루
 *
 * 항목 API(/api/entries)와 따로 둔 이유: 편집기는 여러 줄과 배경색을 한 번에 고치므로,
 * 줄마다 따로 호출하면 중간에 하나가 실패했을 때 절반만 저장된다.
 * "하루"를 하나의 리소스로 보고 PUT 으로 교체하면 서버가 한 트랜잭션으로 처리한다.
 *
 * 주의: id 가 없는 줄은 보낼 때마다 새로 만들어진다 (완전한 멱등은 아님).
 * 그래서 화면은 저장 응답의 id 로 상태를 갱신하고, 다음 저장부터는 그 id 를 붙여 보내야 한다.
 */
@RestController
@RequestMapping("/api/days")
public class CalendarDayController {

    private final CalendarDayService service;

    public CalendarDayController(CalendarDayService service) {
        this.service = service;
    }

    @GetMapping
    public List<DayStyleResponse> listDecorated(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findDecorated(from, to).stream()
                .map(DayStyleResponse::from)
                .toList();
    }

    @GetMapping("/{date}")
    public DayResponse get(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return DayResponse.from(service.findDay(date));
    }

    @PutMapping("/{date}")
    public DayResponse save(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestBody DayRequest request) {
        List<DayEntryLine> lines = request.entries() == null ? null
                : request.entries().stream().map(CalendarDayController::toLine).toList();
        return DayResponse.from(service.saveDay(date, request.backgroundColor(), lines));
    }

    /** 배열 안의 null 원소([{...}, null])는 NPE(500) 대신 400 으로 */
    private static DayEntryLine toLine(DayEntryLineRequest line) {
        if (line == null) {
            throw new IllegalArgumentException("빈 줄(null)은 보낼 수 없습니다");
        }
        return line.toLine();
    }
}
