package io.github.JamongFriend.HayaAi.calendar.presentation.dto;

import io.github.JamongFriend.HayaAi.calendar.application.UpcomingRecurrence;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.Recurrence;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.RecurrenceFrequency;

import java.time.LocalDate;

/**
 * 반복 일정 목록의 한 줄.
 *
 * @param until       마지막 날짜, 무제한이면 null
 * @param nextEntryId 다음 항목의 id. 수정·삭제는 이 항목부터 적용한다
 */
public record RecurrenceSummaryResponse(Long id, String content, String color, RecurrenceFrequency frequency,
                                        LocalDate anchorDate, LocalDate until, Long nextEntryId, LocalDate nextDate) {

    public static RecurrenceSummaryResponse from(UpcomingRecurrence upcoming) {
        Recurrence rule = upcoming.rule();
        return new RecurrenceSummaryResponse(rule.getId(), rule.getContent(), rule.getColor(), rule.getFrequency(),
                rule.getAnchorDate(), rule.getLastDate(), upcoming.next().getId(), upcoming.next().getDate());
    }
}
