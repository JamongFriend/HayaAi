package io.github.JamongFriend.HayaAi.calendar.domain.setting;

/**
 * 월간 달력 보기 방식 (설정 > 캘린더 > 스타일).
 *
 * DB 에는 이름(문자열)으로 저장한다 (@Enumerated(STRING)). 순서 번호로 저장하면 값을 중간에 추가할 때 기존 데이터의 뜻이 바뀐다.
 */
public enum CalendarStyle {

    /** 변동 월: 그 달 + 앞뒤 달이 조금씩 (지난달 마지막 주, 다음 달 첫 주) */
    ROLLING_MONTH,

    /** 전체 월: 그 달(1일 ~ 말일)만 */
    FULL_MONTH
}
