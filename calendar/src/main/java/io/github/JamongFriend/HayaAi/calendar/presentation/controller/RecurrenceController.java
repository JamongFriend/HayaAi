package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceService;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.CalendarEntryResponse;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.NewRecurrenceRequest;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.RecurrenceSummaryResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 반복 일정 모아 보기 API. 옵션 메뉴의 "반복 일정" 창이 쓴다.
 *
 * GET  /api/recurrences   앞으로 남은 일정이 있는 반복 전체 (다음 날짜 순)
 * POST /api/recurrences   시작 날짜를 정해 새로 만들기 → 201, 첫 항목
 *
 * 수정·삭제 주소는 따로 없다: 목록이 주는 nextEntryId 로 /api/entries/{id}/recurrence 를 쓴다.
 * → "어느 날부터 바꿀지"의 규칙이 한 곳(그 항목의 날짜부터)에만 있다.
 */
@RestController
@RequestMapping("/api/recurrences")
public class RecurrenceController {

    private final RecurrenceService service;

    public RecurrenceController(RecurrenceService service) {
        this.service = service;
    }

    @GetMapping
    public List<RecurrenceSummaryResponse> list() {
        return service.findUpcoming().stream().map(RecurrenceSummaryResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarEntryResponse create(@RequestBody NewRecurrenceRequest request) {
        return CalendarEntryResponse.from(service.create(request.startDate(), request.toCommand()));
    }
}
