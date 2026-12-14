package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceEnd;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceFrequency;

/** 반복 걸기/바꾸기 입력. 내용과 글자색은 그날 항목과 이후 항목에 함께 적용된다 */
public record RecurrenceCommand(String content, String color, RecurrenceFrequency frequency, RecurrenceEnd end) {
}
