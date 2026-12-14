package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.CalendarSettingService;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CalendarSetting;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CellBehaviorOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.CellDisplayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.ColorOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.RestDayOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.ShortcutOptions;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.TextStyle;
import io.github.JamongFriend.HayaAi.calendar.domain.setting.WeekOptions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.util.Set;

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
                                  "cellSound": { "editSaved": "TICK" },
                                  "calendarFont": { "family": "메이플스토리", "size": 15, "bold": true, "italic": false, "color": "#000080" },
                                  "entryFont": { "family": null, "size": 12, "bold": false, "italic": true, "color": "#FFFFFF" },
                                  "colors": { "calendarBackground": "#111111", "restDayBackground": "#222222", "todayBorder": "#333333",
                                              "headerButton": "#444444", "holidayText": "#555555", "solarTermText": null },
                                  "week": { "startDay": "MONDAY", "firstWeek": 10 },
                                  "restDays": { "show": true, "days": ["SUNDAY", "FRIDAY"] },
                                  "shortcuts": { "toggleDone": { "enabled": true, "keys": "Ctrl+Alt+D" }, "saveEdit": { "enabled": false, "keys": "Ctrl+Shift+S" } } }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.layout.style").value("FULL_MONTH"))
                .andExpect(jsonPath("$.display.weekNumbers").value(true))
                .andExpect(jsonPath("$.display.transparency").value(40))
                .andExpect(jsonPath("$.lunar.showLunar").value(true))
                .andExpect(jsonPath("$.cellStyle.marker").value("DOT"))
                .andExpect(jsonPath("$.cellStyle.cellGap").value(4))
                .andExpect(jsonPath("$.cellStyle.lineGap").value(3))
                .andExpect(jsonPath("$.cellSound.editSaved").value("TICK"))
                .andExpect(jsonPath("$.calendarFont.family").value("메이플스토리"))
                .andExpect(jsonPath("$.entryFont.color").value("#ffffff"))
                .andExpect(jsonPath("$.colors.restDayBackground").value("#222222"))
                .andExpect(jsonPath("$.colors.holidayText").value("#555555"))
                .andExpect(jsonPath("$.week.startDay").value("MONDAY"))
                .andExpect(jsonPath("$.restDays.days[0]").value("FRIDAY"))
                .andExpect(jsonPath("$.shortcuts.toggleDone.keys").value("Ctrl+Alt+D"));

        // boolean 이 여러 개라 순서가 뒤바뀌지 않았는지 서비스가 받은 값으로 확인한다
        ArgumentCaptor<CalendarSetting> captor = ArgumentCaptor.forClass(CalendarSetting.class);
        verify(service).update(captor.capture());
        assertEquals(new CellDisplayOptions(false, true, true, false, false), captor.getValue().getCellDisplay());
        assertEquals(new CellBehaviorOptions(true, true, true), captor.getValue().getCellBehavior());
        assertEquals(new TextStyle("메이플스토리", 15, true, false, "#000080"), captor.getValue().getCalendarFont());
        assertEquals(new TextStyle(null, 12, false, true, "#ffffff"), captor.getValue().getEntryFont());
        assertEquals(new ColorOptions("#111111", "#222222", "#333333", "#444444", "#555555", null), captor.getValue().getColors());
        assertEquals(new WeekOptions(DayOfWeek.MONDAY, 10), captor.getValue().getWeek());
        assertEquals(new RestDayOptions(true, Set.of(DayOfWeek.FRIDAY, DayOfWeek.SUNDAY)), captor.getValue().getRestDays());
        assertEquals(new ShortcutOptions(true, "Ctrl+Alt+D", false, "Ctrl+Shift+S"), captor.getValue().getShortcuts());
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
                                  "cellSound": { "editSaved": "TICK" },
                                  "calendarFont": { "family": "메이플스토리", "size": 15, "bold": true, "italic": false, "color": "#000080" },
                                  "entryFont": { "family": null, "size": 12, "bold": false, "italic": true, "color": "#FFFFFF" },
                                  "colors": { "calendarBackground": "#111111", "restDayBackground": "#222222", "todayBorder": "#333333",
                                              "headerButton": "#444444", "holidayText": "#555555", "solarTermText": null },
                                  "week": { "startDay": "MONDAY", "firstWeek": 10 },
                                  "restDays": { "show": true, "days": ["SUNDAY", "FRIDAY"] },
                                  "shortcuts": { "toggleDone": { "enabled": true, "keys": "Ctrl+Alt+D" }, "saveEdit": { "enabled": false, "keys": "Ctrl+Shift+S" } } }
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
                                  "cellSound": { "editSaved": "TICK" },
                                  "calendarFont": { "family": "메이플스토리", "size": 15, "bold": true, "italic": false, "color": "#000080" },
                                  "entryFont": { "family": null, "size": 12, "bold": false, "italic": true, "color": "#FFFFFF" },
                                  "colors": { "calendarBackground": "#111111", "restDayBackground": "#222222", "todayBorder": "#333333",
                                              "headerButton": "#444444", "holidayText": "#555555", "solarTermText": null },
                                  "week": { "startDay": "MONDAY", "firstWeek": 10 },
                                  "restDays": { "show": true, "days": ["SUNDAY", "FRIDAY"] },
                                  "shortcuts": { "toggleDone": { "enabled": true, "keys": "Ctrl+Alt+D" }, "saveEdit": { "enabled": false, "keys": "Ctrl+Shift+S" } } }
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
                                  "cellSound": { "editSaved": "TICK" },
                                  "calendarFont": { "family": "메이플스토리", "size": 15, "bold": true, "italic": false, "color": "#000080" },
                                  "entryFont": { "family": null, "size": 12, "bold": false, "italic": true, "color": "#FFFFFF" },
                                  "colors": { "calendarBackground": "#111111", "restDayBackground": "#222222", "todayBorder": "#333333",
                                              "headerButton": "#444444", "holidayText": "#555555", "solarTermText": null },
                                  "week": { "startDay": "MONDAY", "firstWeek": 10 },
                                  "restDays": { "show": true, "days": ["SUNDAY", "FRIDAY"] },
                                  "shortcuts": { "toggleDone": { "enabled": true, "keys": "Ctrl+Alt+D" }, "saveEdit": { "enabled": false, "keys": "Ctrl+Shift+S" } } }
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
                                  "cellSound": { "editSaved": "TICK" },
                                  "calendarFont": { "family": "메이플스토리", "size": 15, "bold": true, "italic": false, "color": "#000080" },
                                  "entryFont": { "family": null, "size": 12, "bold": false, "italic": true, "color": "#FFFFFF" },
                                  "colors": { "calendarBackground": "#111111", "restDayBackground": "#222222", "todayBorder": "#333333",
                                              "headerButton": "#444444", "holidayText": "#555555", "solarTermText": null },
                                  "week": { "startDay": "MONDAY", "firstWeek": 10 },
                                  "restDays": { "show": true, "days": ["SUNDAY", "FRIDAY"] },
                                  "shortcuts": { "toggleDone": { "enabled": true, "keys": "Ctrl+Alt+D" }, "saveEdit": { "enabled": false, "keys": "Ctrl+Shift+S" } } }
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
