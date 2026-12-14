package io.github.JamongFriend.HayaAi.calendar.domain.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 색 값 규칙 */
class ColorCodeTest {

    @Test
    void 빈_값은_기본색() {
        assertNull(ColorCode.normalize(null));
        assertNull(ColorCode.normalize("  "));
    }

    @Test
    void 대문자와_앞뒤_공백은_정리한다() {
        assertEquals("#ffe0cc", ColorCode.normalize(" #FFE0CC "));
    }

    @Test
    void rrggbb_형식이_아니면_거절한다() {
        assertThrows(IllegalArgumentException.class, () -> ColorCode.normalize("red"));
        assertThrows(IllegalArgumentException.class, () -> ColorCode.normalize("#fff"));          // 3자리 줄임
        assertThrows(IllegalArgumentException.class, () -> ColorCode.normalize("ffe0cc"));        // # 없음
        assertThrows(IllegalArgumentException.class, () -> ColorCode.normalize("#ffe0cc; x"));   // 뒤에 다른 글자
    }
}
