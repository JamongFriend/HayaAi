package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

/** 요청한 id 의 항목이 없을 때. CalendarApiExceptionHandler 가 404 로 바꾼다 */
public class CalendarEntryNotFoundException extends RuntimeException {

    public CalendarEntryNotFoundException(Long id) {
        super("id " + id + " 에 해당하는 항목이 없습니다");
    }
}
