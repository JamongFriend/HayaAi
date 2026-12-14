package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.application.RecurrenceCommand;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceEnd;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceFrequency;

import java.time.LocalDate;

/**
 * 반복 일정 새로 만들기 요청. 나머지 값의 뜻은 RecurrenceRequest 와 같다.
 *
 * @param startDate 첫 날짜. 요일·며칠이 여기서 정해진다 (금요일에 시작하는 매주 반복 = 매주 금요일)
 */
public record NewRecurrenceRequest(LocalDate startDate, String content, String color,
                                   RecurrenceFrequency frequency, Integer count, LocalDate until) {

    public RecurrenceCommand toCommand() {
        return new RecurrenceCommand(content, color, frequency, new RecurrenceEnd(count, until));
    }
}
