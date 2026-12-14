package io.github.JamongFriend.HayaAi.calendar.domain.specialday;

/** 특일 종류. DB 에는 이름(문자열)으로 저장한다 */
public enum SpecialDayKind {

    /** 공휴일 (빨간 날): 설날, 추석, 대체공휴일, 선거일, 임시공휴일 등 */
    HOLIDAY,

    /** 24절기: 입춘, 하지, 대설 등 (쉬는 날 아님) */
    SOLAR_TERM
}
