package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.Recurrence;

/** 아직 남은 일정이 있는 반복. next = 오늘 이후(당일 포함) 완료하지 않은 첫 항목 */
public record UpcomingRecurrence(Recurrence rule, CalendarEntry next) {
}
