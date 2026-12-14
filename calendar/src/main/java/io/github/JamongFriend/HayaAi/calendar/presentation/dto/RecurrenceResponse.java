package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.Recurrence;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceFrequency;

import java.time.LocalDate;

/**
 * 항목에 걸린 반복.
 *
 * @param anchorDate 날짜 계산의 기준일. 매월 31일 반복을 2월 28일에 열어도 "31일"이라고 보여 줄 수 있게
 * @param until      마지막 날짜, 무제한이면 null (횟수로 정한 것도 마지막 날짜로 바뀌어 있다)
 */
public record RecurrenceResponse(RecurrenceFrequency frequency, LocalDate anchorDate, LocalDate until) {

    public static RecurrenceResponse from(Recurrence recurrence) {
        return new RecurrenceResponse(recurrence.getFrequency(), recurrence.getAnchorDate(), recurrence.getLastDate());
    }
}
