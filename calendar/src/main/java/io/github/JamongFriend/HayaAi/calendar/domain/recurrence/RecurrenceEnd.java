package io.github.JamongFriend.HayaAi.calendar.domain.recurrence;

import java.time.LocalDate;

/**
 * 반복을 언제 끝낼지: 횟수 또는 날짜. 둘 다 null 이면 무제한.
 *
 * @param count 반복을 거는 날을 포함한 횟수
 * @param until 이 날까지 (당일 포함)
 */
public record RecurrenceEnd(Integer count, LocalDate until) {

    public static final RecurrenceEnd NEVER = new RecurrenceEnd(null, null);

    public RecurrenceEnd {
        if (count != null && until != null) {
            throw new IllegalArgumentException("반복 종료는 횟수와 날짜 중 하나만 정할 수 있습니다");
        }
        if (count != null && (count < 1 || count > Recurrence.MAX_COUNT)) {
            throw new IllegalArgumentException("반복 횟수는 1~" + Recurrence.MAX_COUNT + " 사이여야 합니다: " + count);
        }
    }
}
