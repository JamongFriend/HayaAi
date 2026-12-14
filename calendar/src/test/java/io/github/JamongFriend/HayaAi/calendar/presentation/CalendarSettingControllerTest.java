package io.github.JamongFriend.HayaAi.calendar.presentation;

import io.github.JamongFriend.HayaAi.calendar.application.CalendarSettingService;
import io.github.JamongFriend.HayaAi.calendar.domain.CalendarSetting;
import io.github.JamongFriend.HayaAi.calendar.domain.CellBehaviorOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.CellDisplayOptions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 캘린더 설정 API 슬라이스 테스트 (서비스는 mock) */
@WebMvcTest(CalendarSettingController.class)
class CalendarSettingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CalendarSettingService service;

    @Test
    void 현재_설정을_돌려준다() throws Exception {
        given(service.get()).willReturn(CalendarSetting.defaults());

        mockMvc.perform(get("/api/calendar-settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.layout.style").value("ROLLING_MONTH"))
                .andExpect(jsonPath("$.layout.maxRows").value(6))
                .andExpect(jsonPath("$.layout.pastWeeks").value(1))
                .andExpect(jsonPath("$.display.monthGap").value(true))
                .andExpect(jsonPath("$.display.transparency").value(20))
                .andExpect(jsonPath("$.holiday.show").value(true))
                .andExpect(jsonPath("$.lunar.showLunar").value(false))
                .andExpect(jsonPath("$.lunar.showSolarTerms").value(true))
                .andExpect(jsonPath("$.cellStyle.marker").value("NUMBER"))
                .andExpect(jsonPath("$.cellDisplay.showDone").value(true))
                .andExpect(jsonPath("$.cellSound.editSaved").value("NONE"));
    }

    @Test
    void 설정을_저장한다() throws Exception {
        given(service.update(any())).willAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(put("/api/calendar-settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "layout": { "style": "FULL_MONTH", "maxRows": 5, "pastWeeks": 0 },
                                  "display": { "monthGap": false, "weekNumbers": true, "shadow": true, "glass": false, "transparency": 40 },
                                  "holiday": { "show": true },
                                  "lunar": { "showLunar": true, "showSolarTerms": false },
                                  "cellStyle": { "marker": "DOT", "cellGap": 4, "lineGap": 3 },
                                  "cellDisplay": { "editorCheckbox": false, "cellCheckbox": true, "singleLine": true, "showDone": false, "doneIcon": false },
                                  "cellBehavior": { "doneToBottom": true, "sortByTime": true, "autoHeight": true },
                                  "cellSound": { "editSaved": "TICK" } }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.layout.style").value("FULL_MONTH"))
                .andExpect(jsonPath("$.display.weekNumbers").value(true))
                .andExpect(jsonPath("$.display.transparency").value(40))
                .andExpect(jsonPath("$.lunar.showLunar").value(true))
                .andExpect(jsonPath("$.cellStyle.marker").value("DOT"))
                .andExpect(jsonPath("$.cellStyle.cellGap").value(4))
                .andExpect(jsonPath("$.cellStyle.lineGap").value(3))
                .andExpect(jsonPath("$.cellSound.editSaved").value("TICK"));

        // boolean 이 여러 개라 순서가 뒤바뀌지 않았는지 서비스가 받은 값으로 확인한다
        ArgumentCaptor<CalendarSetting> captor = ArgumentCaptor.forClass(CalendarSetting.class);
        verify(service).update(captor.capture());
        assertEquals(new CellDisplayOptions(false, true, true, false, false), captor.getValue().getCellDisplay());
        assertEquals(new CellBehaviorOptions(true, true, true), captor.getValue().getCellBehavior());
    }

    @Test
    void 규칙에_어긋난_값은_서비스까지_가지_않고_400() throws Exception {
        mockMvc.perform(put("/api/calendar-settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "layout": { "style": "ROLLING_MONTH", "maxRows": 3, "pastWeeks": 3 },
                                  "display": { "monthGap": true, "weekNumbers": false, "shadow": false, "glass": false, "transparency": 20 },
                                  "holiday": { "show": true },
                                  "lunar": { "showLunar": true, "showSolarTerms": false },
                                  "cellStyle": { "marker": "DOT", "cellGap": 4, "lineGap": 3 },
                                  "cellDisplay": { "editorCheckbox": false, "cellCheckbox": true, "singleLine": true, "showDone": false, "doneIcon": false },
                                  "cellBehavior": { "doneToBottom": true, "sortByTime": true, "autoHeight": true },
                                  "cellSound": { "editSaved": "TICK" } }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("지나간 주 표시(3)는 최대 행(3)보다 작아야 합니다"));
        verify(service, never()).update(any());
    }

    @Test
    void 없는_보기_방식이면_400() throws Exception {
        mockMvc.perform(put("/api/calendar-settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "layout": { "style": "WEEKLY", "maxRows": 6, "pastWeeks": 1 },
                                  "display": { "monthGap": true, "weekNumbers": false, "shadow": false, "glass": false, "transparency": 20 },
                                  "holiday": { "show": true },
                                  "lunar": { "showLunar": true, "showSolarTerms": false },
                                  "cellStyle": { "marker": "DOT", "cellGap": 4, "lineGap": 3 },
                                  "cellDisplay": { "editorCheckbox": false, "cellCheckbox": true, "singleLine": true, "showDone": false, "doneIcon": false },
                                  "cellBehavior": { "doneToBottom": true, "sortByTime": true, "autoHeight": true },
                                  "cellSound": { "editSaved": "TICK" } }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 투명도가_범위를_넘으면_400() throws Exception {
        mockMvc.perform(put("/api/calendar-settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "layout": { "style": "ROLLING_MONTH", "maxRows": 6, "pastWeeks": 1 },
                                  "display": { "monthGap": true, "weekNumbers": false, "shadow": false, "glass": false, "transparency": 95 },
                                  "holiday": { "show": true },
                                  "lunar": { "showLunar": true, "showSolarTerms": false },
                                  "cellStyle": { "marker": "DOT", "cellGap": 4, "lineGap": 3 },
                                  "cellDisplay": { "editorCheckbox": false, "cellCheckbox": true, "singleLine": true, "showDone": false, "doneIcon": false },
                                  "cellBehavior": { "doneToBottom": true, "sortByTime": true, "autoHeight": true },
                                  "cellSound": { "editSaved": "TICK" } }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("투명도는 0~90% 사이여야 합니다: 95"));
        verify(service, never()).update(any());
    }

    @Test
    void 칸_간격이_범위를_넘으면_400() throws Exception {
        mockMvc.perform(put("/api/calendar-settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "layout": { "style": "ROLLING_MONTH", "maxRows": 6, "pastWeeks": 1 },
                                  "display": { "monthGap": true, "weekNumbers": false, "shadow": false, "glass": false, "transparency": 20 },
                                  "holiday": { "show": true },
                                  "lunar": { "showLunar": true, "showSolarTerms": false },
                                  "cellStyle": { "marker": "DOT", "cellGap": 11, "lineGap": 3 },
                                  "cellDisplay": { "editorCheckbox": false, "cellCheckbox": true, "singleLine": true, "showDone": false, "doneIcon": false },
                                  "cellBehavior": { "doneToBottom": true, "sortByTime": true, "autoHeight": true },
                                  "cellSound": { "editSaved": "TICK" } }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("칸 간격은 0~10 사이여야 합니다: 11"));
        verify(service, never()).update(any());
    }

    @Test
    void 묶음이_빠지면_400() throws Exception {
        mockMvc.perform(put("/api/calendar-settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "layout": { "style": "ROLLING_MONTH", "maxRows": 6, "pastWeeks": 1 } }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 되돌리기() throws Exception {
        given(service.reset()).willReturn(CalendarSetting.defaults());

        mockMvc.perform(delete("/api/calendar-settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.layout.style").value("ROLLING_MONTH"));
    }
}
