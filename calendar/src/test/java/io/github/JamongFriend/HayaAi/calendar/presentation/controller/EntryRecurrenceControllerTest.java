package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceCommand;
import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceService;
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
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 반복 API 슬라이스 테스트 (서비스는 mock) */
@WebMvcTest(EntryRecurrenceController.class)
class EntryRecurrenceControllerTest {

    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);
    private static final String URL = "/api/entries/3/recurrence";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecurrenceService service;

    @Test
    void 걸려_있는_반복을_돌려준다() throws Exception {
        given(service.findByEntry(3L)).willReturn(Optional.of(
                new Recurrence(FRIDAY, RecurrenceFrequency.WEEKLY, new RecurrenceEnd(3, null), "알바", null)));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.frequency").value("WEEKLY"))
                .andExpect(jsonPath("$.anchorDate").value("2026-12-11"))
                .andExpect(jsonPath("$.until").value("2026-12-25"));
    }

    @Test
    void 반복_항목이_아니면_404() throws Exception {
        given(service.findByEntry(3L)).willReturn(Optional.empty());
        mockMvc.perform(get(URL)).andExpect(status().isNotFound());
    }

    @Test
    void 반복을_건다() throws Exception {
        CalendarEntry entry = new CalendarEntry(FRIDAY, "알바", 1);
        entry.joinRecurrence(7L);
        given(service.repeat(3L, new RecurrenceCommand("알바", null, RecurrenceFrequency.MONTHLY,
                new RecurrenceEnd(null, LocalDate.of(2027, 6, 30))))).willReturn(Optional.of(entry));

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "content": "알바", "color": null, "frequency": "MONTHLY", "count": null, "until": "2027-06-30" }"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recurrenceId").value(7));
    }

    @Test
    void 횟수와_날짜를_함께_보내면_400() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "content": "알바", "frequency": "DAILY", "count": 3, "until": "2027-06-30" }"""))
                .andExpect(status().isBadRequest());
        verify(service, never()).repeat(any(), any());
    }

    @Test
    void 끝내면_204_없는_항목이면_404() throws Exception {
        given(service.stopFrom(3L)).willReturn(true, false);
        mockMvc.perform(delete(URL)).andExpect(status().isNoContent());
        mockMvc.perform(delete(URL)).andExpect(status().isNotFound());
    }
}
