package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceCommand;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceEnd;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceFrequency;

import java.time.LocalDate;

/**
 * 반복 걸기/바꾸기 요청.
 *
 * 예: { "content": "알바 (17:30 - 20:30)", "color": null, "frequency": "WEEKLY", "count": null, "until": "2027-02-26" }
 *
 * @param count 그날을 포함한 횟수. until 과 함께 쓸 수 없다. 둘 다 null 이면 무제한
 */
public record RecurrenceRequest(String content, String color, RecurrenceFrequency frequency, Integer count, LocalDate until) {

    public RecurrenceCommand toCommand() {
        return new RecurrenceCommand(content, color, frequency, new RecurrenceEnd(count, until));
    }
}
