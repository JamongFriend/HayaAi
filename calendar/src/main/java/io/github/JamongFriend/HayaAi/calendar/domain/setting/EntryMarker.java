package io.github.JamongFriend.HayaAi.calendar.domain.setting;

/** 달력 칸에서 항목 앞에 붙는 표시 (설정 > 셀 > 스타일). CalendarStyle 처럼 DB 에는 이름으로 저장한다 */
public enum EntryMarker {

    /** 아무것도 붙이지 않는다 */
    NONE,

    /** 번호: 1. 2. 3. */
    NUMBER,

    /** 점 */
    DOT
}
