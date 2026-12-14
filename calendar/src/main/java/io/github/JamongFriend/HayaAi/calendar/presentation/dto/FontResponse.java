package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.application.InstalledFont;

/** 설치된 글꼴. korean = 한글을 그릴 수 있는지 (아니면 한글은 기본 글꼴로 보인다) */
public record FontResponse(String name, boolean korean) {

    public static FontResponse from(InstalledFont font) {
        return new FontResponse(font.name(), font.korean());
    }
}
