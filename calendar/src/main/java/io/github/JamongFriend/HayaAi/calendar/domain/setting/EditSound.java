package io.github.JamongFriend.HayaAi.calendar.domain.setting;

/**
 * 하루 목록을 편집하고 저장했을 때 나는 소리 (설정 > 셀 > 소리).
 * 서버는 무엇을 골랐는지만 저장한다. 실제 소리는 화면이 만들어 낸다 (음원 파일 없음).
 */
public enum EditSound {
    NONE,
    TICK,
    POP,
    BELL
}
