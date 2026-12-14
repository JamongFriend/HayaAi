package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;

import java.time.LocalDate;
import java.util.List;

/**
 * 하루의 모습: 날짜 칸 배경색 + 그날 목록 (적은 순서대로). 팝업 편집기가 열고 저장하는 단위다.
 *
 * @param backgroundColor 날짜 칸 배경색 #rrggbb, 없으면 null
 */
public record DaySnapshot(LocalDate date, String backgroundColor, List<CalendarEntry> entries) {
}
