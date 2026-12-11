package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import java.util.List;

/**
 * 하루 저장 요청 본문 (PUT /api/days/{date}).
 *
 * 예: { "backgroundColor": "#ffe0cc",
 *       "entries": [ { "id": 3, "content": "운동", "done": false, "color": "#7cb342" } ] }
 *
 * @param backgroundColor 날짜 칸 배경색, 지우려면 null
 * @param entries         그날 목록의 최종 모습. 배열 순서가 곧 줄 순서, 모두 지우려면 빈 배열
 */
public record DayRequest(String backgroundColor, List<DayEntryLineRequest> entries) {
}
