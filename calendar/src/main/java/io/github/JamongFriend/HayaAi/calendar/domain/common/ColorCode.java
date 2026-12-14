package io.github.JamongFriend.HayaAi.calendar.domain.common;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 색 값 규칙: "#rrggbb" (16진수 6자리) 또는 없음(null = 기본색).
 *
 * 화면의 색 이름("보라")이 아니라 색 값 자체를 저장한다 → 팔레트 구성이 바뀌거나 "직접 고르기"로 고른 색도 그대로 담을 수 있다.
 * 항목 글자색(CalendarEntry.color)과 날짜 배경색(CalendarDay.backgroundColor)이 같은 규칙을 쓴다.
 */
public final class ColorCode {

    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");

    private ColorCode() {
    }

    /**
     * 검증 + 정규화. null 이나 빈 값은 "기본색"(null), 그 외에는 소문자 "#rrggbb" 로 바꾼다.
     * 소문자로 맞추는 이유: "#FF0000" 과 "#ff0000" 이 다른 값으로 저장되지 않게
     */
    public static String normalize(String color) {
        if (color == null || color.isBlank()) {
            return null;
        }
        String stripped = color.strip();
        if (!HEX.matcher(stripped).matches()) {
            throw new IllegalArgumentException("색은 #rrggbb 형식이어야 합니다: " + color);
        }
        return stripped.toLowerCase(Locale.ROOT);
    }
}
