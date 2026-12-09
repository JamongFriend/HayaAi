package io.github.JamongFriend.HayaAi.calendar.presentation;

import io.github.JamongFriend.HayaAi.calendar.application.CalendarEntryService;
import io.github.JamongFriend.HayaAi.calendar.domain.CalendarEntry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 컨트롤러 슬라이스 테스트: 웹 계층만 띄우고 서비스는 가짜(mock)로 둔다 → DB 없이 실행.
 * 확인하는 것: URL·HTTP 메서드 매핑, JSON 변환, 상태 코드, 오류 응답 형식.
 */
@WebMvcTest(CalendarEntryController.class)
class CalendarEntryControllerTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CalendarEntryService service;

    /** 저장된 것처럼 id 를 채운 항목 (id 는 DB가 만들어 주는 값이라 테스트에서는 직접 넣는다) */
    private static CalendarEntry saved(Long id, LocalTime time, String content) {
        CalendarEntry entry = new CalendarEntry(DAY, time, content);
        ReflectionTestUtils.setField(entry, "id", id);
        return entry;
    }

    @Test
    void 기간으로_조회하면_항목_목록을_돌려준다() throws Exception {
        given(service.findBetween(DAY, DAY.plusDays(6)))
                .willReturn(List.of(saved(1L, null, "이력서 수정"), saved(2L, LocalTime.of(15, 0), "팀 회의")));

        mockMvc.perform(get("/api/entries").param("from", "2026-12-10").param("to", "2026-12-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].time").doesNotExist())
                .andExpect(jsonPath("$[1].time").value("15:00"))
                .andExpect(jsonPath("$[1].content").value("팀 회의"));
    }

    @Test
    void 추가하면_201과_Location_헤더를_돌려준다() throws Exception {
        given(service.add(DAY, LocalTime.of(15, 0), "팀 회의")).willReturn(saved(7L, LocalTime.of(15, 0), "팀 회의"));

        mockMvc.perform(post("/api/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-10", "time": "15:00", "content": "팀 회의"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/entries/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void 도메인_검증에_실패하면_400_Problem_Details() throws Exception {
        given(service.add(any(), any(), any())).willThrow(new IllegalArgumentException("내용은 비어 있을 수 없습니다"));

        mockMvc.perform(post("/api/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-10", "content": " "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("내용은 비어 있을 수 없습니다"));
    }

    @Test
    void 날짜_형식이_틀리면_400() throws Exception {
        mockMvc.perform(get("/api/entries").param("from", "12월10일").param("to", "2026-12-16"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 완료_체크하면_done이_true() throws Exception {
        CalendarEntry entry = saved(3L, null, "이력서 수정");
        entry.complete();
        given(service.complete(3L)).willReturn(Optional.of(entry));

        mockMvc.perform(put("/api/entries/3/done"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(true));
    }

    @Test
    void 없는_항목을_수정하면_404() throws Exception {
        given(service.update(any(), any(), any(), any())).willReturn(Optional.empty());

        mockMvc.perform(put("/api/entries/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-10", "content": "회의"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("id 99 에 해당하는 항목이 없습니다"));
    }

    @Test
    void 삭제하면_204() throws Exception {
        given(service.delete(5L)).willReturn(true);

        mockMvc.perform(delete("/api/entries/5"))
                .andExpect(status().isNoContent());
    }
}
