package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceCommand;
import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceService;
import io.github.JamongFriend.HayaAi.calendar.application.UpcomingRecurrence;
import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.Recurrence;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceEnd;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceFrequency;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 반복 일정 모아 보기 API 슬라이스 테스트 (서비스는 mock) */
@WebMvcTest(RecurrenceController.class)
class RecurrenceControllerTest {

    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecurrenceService service;

    @Test
    void 목록은_규칙과_다음_날짜를_준다() throws Exception {
        Recurrence rule = new Recurrence(FRIDAY, RecurrenceFrequency.WEEKLY, RecurrenceEnd.NEVER, "알바", "#ff8a8a");
        given(service.findUpcoming()).willReturn(List.of(
                new UpcomingRecurrence(rule, new CalendarEntry(FRIDAY.plusWeeks(1), "알바 대타", 1))));

        mockMvc.perform(get("/api/recurrences"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("알바"))
                .andExpect(jsonPath("$[0].frequency").value("WEEKLY"))
                .andExpect(jsonPath("$[0].anchorDate").value("2026-12-11"))
                .andExpect(jsonPath("$[0].until").isEmpty())
                .andExpect(jsonPath("$[0].nextDate").value("2026-12-18"));
    }

    @Test
    void 시작_날짜로_새로_만들면_201() throws Exception {
        given(service.create(FRIDAY, new RecurrenceCommand("알바", null, RecurrenceFrequency.WEEKLY, new RecurrenceEnd(5, null))))
                .willReturn(new CalendarEntry(FRIDAY, "알바", 1));

        mockMvc.perform(post("/api/recurrences").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "startDate": "2026-12-11", "content": "알바", "frequency": "WEEKLY", "count": 5 }"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.date").value("2026-12-11"));
    }
}
