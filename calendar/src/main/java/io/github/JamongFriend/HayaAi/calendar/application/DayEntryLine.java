package io.github.JamongFriend.HayaAi.calendar.application;

/**
 * 하루 목록을 통째로 저장할 때의 한 줄 (CalendarEntryService.replaceDay 의 입력).
 *
 * @param id      기존 항목이면 그 id, 새로 적은 줄이면 null
 * @param content 줄에 적은 내용 그대로 (시각 표기 포함)
 * @param done    완료 여부
 * @param color   글자색 #rrggbb, 기본색이면 null
 *
 * 순서는 필드로 받지 않고 목록에서의 위치로 정한다 → 클라이언트가 순서 번호를 잘못 보낼 일이 없다.
 * 웹 요청 DTO 와 따로 둔 이유: 서비스가 presentation 계층(웹 형식)에 의존하지 않게
 */
public record DayEntryLine(Long id, String content, boolean done, String color) {
}
