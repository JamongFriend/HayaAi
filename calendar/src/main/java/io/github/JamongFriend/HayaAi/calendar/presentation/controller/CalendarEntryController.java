package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.CalendarEntryService;
import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.CalendarEntryRequest;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.CalendarEntryResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * 캘린더 항목 REST API. 캘린더 화면이 이 API를 호출한다.
 *
 * GET    /api/entries?from=2026-12-01&to=2026-12-31  기간 조회 (월간 달력 한 화면)
 * POST   /api/entries                                그날 목록 끝에 추가 → 201 Created + Location
 * PUT    /api/entries/{id}                           날짜·내용 수정 (시각은 내용에 괄호로)
 * PUT    /api/entries/{id}/done                      완료 체크
 * DELETE /api/entries/{id}/done                      완료 체크 해제
 * DELETE /api/entries/{id}                           삭제 → 204 No Content
 *
 * 완료를 별도 하위 리소스(/done)로 둔 이유: 체크박스 클릭은 "내용 수정"과 다른 동작이고,
 * PUT/DELETE 로 켜고 끄면 몇 번을 보내도 결과가 같다 (멱등).
 *
 * 컨트롤러는 요청/응답 변환만 한다. 규칙은 도메인, 흐름은 서비스에 있다.
 */
@RestController
@RequestMapping("/api/entries")
public class CalendarEntryController {

    private final CalendarEntryService service;

    public CalendarEntryController(CalendarEntryService service) {
        this.service = service;
    }

    @GetMapping
    public List<CalendarEntryResponse> list(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findBetween(from, to).stream()
                .map(CalendarEntryResponse::from)
                .toList();
    }

    @PostMapping
    public ResponseEntity<CalendarEntryResponse> create(@RequestBody CalendarEntryRequest request) {
        CalendarEntry saved = service.add(request.date(), request.content());
        return ResponseEntity
                .created(URI.create("/api/entries/" + saved.getId()))
                .body(CalendarEntryResponse.from(saved));
    }

    @PutMapping("/{id}")
    public CalendarEntryResponse update(@PathVariable Long id, @RequestBody CalendarEntryRequest request) {
        return service.update(id, request.date(), request.content())
                .map(CalendarEntryResponse::from)
                .orElseThrow(() -> new CalendarEntryNotFoundException(id));
    }

    @PutMapping("/{id}/done")
    public CalendarEntryResponse complete(@PathVariable Long id) {
        return service.complete(id)
                .map(CalendarEntryResponse::from)
                .orElseThrow(() -> new CalendarEntryNotFoundException(id));
    }

    @DeleteMapping("/{id}/done")
    public CalendarEntryResponse reopen(@PathVariable Long id) {
        return service.reopen(id)
                .map(CalendarEntryResponse::from)
                .orElseThrow(() -> new CalendarEntryNotFoundException(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!service.delete(id)) {
            throw new CalendarEntryNotFoundException(id);
        }
        return ResponseEntity.noContent().build();
    }
}
