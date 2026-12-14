package io.github.JamongFriend.HayaAi.calendar.application;

/**
 * 이 PC 에 설치된 글꼴 하나.
 *
 * @param name   글꼴 이름 (한글 이름이 있으면 한글). 화면의 CSS font-family 에 그대로 쓴다
 * @param korean 한글을 그릴 수 있는지
 */
public record InstalledFont(String name, boolean korean) {
}
