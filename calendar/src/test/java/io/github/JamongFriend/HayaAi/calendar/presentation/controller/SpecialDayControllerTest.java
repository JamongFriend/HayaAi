package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.SpecialDayService;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDay;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayKind;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SpecialDayController.class)
class SpecialDayControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SpecialDayService service;

    @Test
    void 기간의_특일() throws Exception {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        given(service.findBetween(from, to)).willReturn(List.of(new SpecialDay(LocalDate.of(2026, 12, 7), "대설", SpecialDayKind.SOLAR_TERM)));

        mockMvc.perform(get("/api/special-days").param("from", "2026-12-01").param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2026-12-07"))
                .andExpect(jsonPath("$[0].name").value("대설"))
                .andExpect(jsonPath("$[0].kind").value("SOLAR_TERM"));
    }

    @Test
    void 기간이_없으면_400() throws Exception {
        mockMvc.perform(get("/api/special-days").param("from", "2026-12-01"))
                .andExpect(status().isBadRequest());
    }
}
