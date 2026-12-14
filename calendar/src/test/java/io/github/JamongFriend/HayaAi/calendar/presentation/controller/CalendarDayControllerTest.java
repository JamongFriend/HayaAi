package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.CalendarDayService;
import io.github.JamongFriend.HayaAi.calendar.application.DayEntryLine;
import io.github.JamongFriend.HayaAi.calendar.application.DaySnapshot;
import io.github.JamongFriend.HayaAi.calendar.domain.day.CalendarDay;
import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 하루 단위 API 슬라이스 테스트 (서비스는 mock → DB 없이 실행) */
@WebMvcTest(CalendarDayController.class)
class CalendarDayControllerTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 16);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CalendarDayService service;

    private static CalendarEntry saved(Long id, String content, int position, String color) {
        CalendarEntry entry = new CalendarEntry(DAY, content, position);
        entry.changeColor(color);
        ReflectionTestUtils.setField(entry, "id", id);
        return entry;
    }

    @Test
    void 기간의_꾸민_날짜들을_돌려준다() throws Exception {
        given(service.findDecorated(DAY, DAY.plusDays(6))).willReturn(List.of(new CalendarDay(DAY, "#ffe0cc")));

        mockMvc.perform(get("/api/days").param("from", "2026-12-16").param("to", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2026-12-16"))
                .andExpect(jsonPath("$[0].backgroundColor").value("#ffe0cc"));
    }

    @Test
    void 하루를_배경색과_적은_순서의_목록으로_돌려준다() throws Exception {
        given(service.findDay(DAY)).willReturn(new DaySnapshot(DAY, "#ffe0cc", List.of(
                saved(1L, "어벤져스 개봉일", 1, "#b388ff"),
                saved(2L, "알바 (17:30 - 20:30)", 2, null))));

        mockMvc.perform(get("/api/days/2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backgroundColor").value("#ffe0cc"))
                .andExpect(jsonPath("$.entries[0].color").value("#b388ff"))
                .andExpect(jsonPath("$.entries[1].time").value("17:30"))
                .andExpect(jsonPath("$.entries[1].endTime").value("20:30"))
                .andExpect(jsonPath("$.entries[1].color").doesNotExist());
    }

    @Test
    void 하루를_저장하면_배경색과_줄을_순서대로_서비스에_넘긴다() throws Exception {
        List<DayEntryLine> expected = List.of(
                new DayEntryLine(null, "알바 (17:30 - 20:30)", false, "#f9a825"),
                new DayEntryLine(1L, "어벤져스 개봉일", true, null));
        given(service.saveDay(DAY, "#ffe0cc", expected)).willReturn(new DaySnapshot(DAY, "#ffe0cc", List.of(
                saved(7L, "알바 (17:30 - 20:30)", 1, "#f9a825"))));

        mockMvc.perform(put("/api/days/2026-12-16")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "backgroundColor": "#ffe0cc",
                                  "entries": [ {"id": null, "content": "알바 (17:30 - 20:30)", "done": false, "color": "#f9a825"},
                                               {"id": 1, "content": "어벤져스 개봉일", "done": true, "color": null} ] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].id").value(7))
                .andExpect(jsonPath("$.entries[0].color").value("#f9a825"));
    }

    @Test
    void 서비스_검증에_실패하면_400_Problem_Details() throws Exception {
        given(service.saveDay(eq(DAY), any(), any())).willThrow(new IllegalArgumentException("색은 #rrggbb 형식이어야 합니다: orange"));

        mockMvc.perform(put("/api/days/2026-12-16")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "backgroundColor": "orange", "entries": [] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("색은 #rrggbb 형식이어야 합니다: orange"));
    }

    @Test
    void 줄_배열에_null_이_있으면_400() throws Exception {
        mockMvc.perform(put("/api/days/2026-12-16")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "backgroundColor": null, "entries": [ null ] }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 날짜_형식이_틀리면_400() throws Exception {
        mockMvc.perform(get("/api/days/12월16일"))
                .andExpect(status().isBadRequest());
    }
}
