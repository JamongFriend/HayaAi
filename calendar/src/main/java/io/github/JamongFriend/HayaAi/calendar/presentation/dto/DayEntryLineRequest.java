package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.application.DayEntryLine;

/**
 * 하루 저장 요청(DayRequest)의 entries 배열 한 줄 (DTO).
 *
 * 예: { "id": 3, "content": "어벤져스 개봉일", "done": true, "color": "#b388ff" }
 *     { "id": null, "content": "알바 (17:30 - 20:30)", "done": false, "color": null }
 *
 * 배열 순서가 곧 화면의 줄 순서다.
 */
public record DayEntryLineRequest(Long id, String content, boolean done, String color) {

    public DayEntryLine toLine() {
        return new DayEntryLine(id, content, done, color);
    }
}
