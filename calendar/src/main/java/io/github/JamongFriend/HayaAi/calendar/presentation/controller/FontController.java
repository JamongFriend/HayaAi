package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import io.github.JamongFriend.HayaAi.calendar.application.FontService;
import io.github.JamongFriend.HayaAi.calendar.presentation.dto.FontResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 이 PC 에 설치된 글꼴. GET /api/fonts → [{ "name": "맑은 고딕", "korean": true }, ...] */
@RestController
@RequestMapping("/api/fonts")
public class FontController {

    private final FontService service;

    public FontController(FontService service) {
        this.service = service;
    }

    @GetMapping
    public List<FontResponse> list() {
        return service.installedFonts().stream().map(FontResponse::from).toList();
    }
}
