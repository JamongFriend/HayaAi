package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.LunarCalendarService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 음력 API (계산만 하는 서비스라 mock 없이 실제 서비스로) */
@WebMvcTest(LunarCalendarController.class)
@Import(LunarCalendarService.class)
class LunarCalendarControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 날짜마다_음력() throws Exception {
        mockMvc.perform(get("/api/lunar-dates").param("from", "2026-02-16").param("to", "2026-02-17"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].date").value("2026-02-17"))
                .andExpect(jsonPath("$[1].month").value(1))
                .andExpect(jsonPath("$[1].day").value(1))
                .andExpect(jsonPath("$[1].label").value("1.1"));
    }

    @Test
    void 거꾸로_된_기간은_400() throws Exception {
        mockMvc.perform(get("/api/lunar-dates").param("from", "2026-02-17").param("to", "2026-02-16"))
                .andExpect(status().isBadRequest());
    }
}
