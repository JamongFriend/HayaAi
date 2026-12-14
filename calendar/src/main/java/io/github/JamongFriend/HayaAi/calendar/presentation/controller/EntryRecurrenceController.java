package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceService;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.CalendarEntryResponse;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.RecurrenceRequest;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.RecurrenceResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 항목의 반복 API. 반복 창이 쓴다.
 *
 * GET    /api/entries/{id}/recurrence   걸려 있는 반복 (반복 항목이 아니면 404)
 * PUT    /api/entries/{id}/recurrence   반복 걸기. 이미 반복이면 그날부터 이후를 모두 바꾼다 → 그날 항목
 * DELETE /api/entries/{id}/recurrence   그날부터 이후를 모두 지우고 반복 끝내기 → 204
 *
 * 반복을 따로 만드는 주소(/api/recurrences)를 두지 않고 항목의 하위 리소스로 둔 이유:
 * 반복은 늘 "달력에 있는 이 항목"에서 시작하고, 수정 범위도 그 항목의 날짜로 정해진다.
 */
@RestController
@RequestMapping("/api/entries/{id}/recurrence")
public class EntryRecurrenceController {

    private final RecurrenceService service;

    public EntryRecurrenceController(RecurrenceService service) {
        this.service = service;
    }

    @GetMapping
    public RecurrenceResponse get(@PathVariable Long id) {
        return service.findByEntry(id)
                .map(RecurrenceResponse::from)
                .orElseThrow(() -> new CalendarEntryNotFoundException(id));
    }

    @PutMapping
    public CalendarEntryResponse repeat(@PathVariable Long id, @RequestBody RecurrenceRequest request) {
        return service.repeat(id, request.toCommand())
                .map(CalendarEntryResponse::from)
                .orElseThrow(() -> new CalendarEntryNotFoundException(id));
    }

    @DeleteMapping
    public ResponseEntity<Void> stop(@PathVariable Long id) {
        if (!service.stopFrom(id)) {
            throw new CalendarEntryNotFoundException(id);
        }
        return ResponseEntity.noContent().build();
    }
}
