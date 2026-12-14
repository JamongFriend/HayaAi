package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.FontService;
import io.github.JamongFriend.HayaAi.calendar.application.InstalledFont;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 글꼴 목록 API. 설치된 글꼴은 PC 마다 달라서 서비스는 mock */
@WebMvcTest(FontController.class)
class FontControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FontService service;

    @Test
    void 설치된_글꼴_목록() throws Exception {
        given(service.installedFonts()).willReturn(List.of(new InstalledFont("맑은 고딕", true), new InstalledFont("Arial", false)));

        mockMvc.perform(get("/api/fonts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("맑은 고딕"))
                .andExpect(jsonPath("$[0].korean").value(true))
                .andExpect(jsonPath("$[1].korean").value(false));
    }
}
