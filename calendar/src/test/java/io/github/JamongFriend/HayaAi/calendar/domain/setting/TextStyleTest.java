package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 글꼴 및 색상 탭 설정 규칙 */
class TextStyleTest {

    @Test
    void 글꼴_이름이_비면_기본_글꼴() {
        assertNull(new TextStyle("  ", 13, false, false, null).family());
        assertEquals("메이플스토리", new TextStyle(" 메이플스토리 ", 13, false, false, null).family());
    }

    @Test
    void 글자_크기는_범위_안에서만() {
        assertDoesNotThrow(() -> new TextStyle(null, TextStyle.MIN_SIZE, false, false, null));
        assertDoesNotThrow(() -> new TextStyle(null, TextStyle.MAX_SIZE, false, false, null));
        assertThrows(IllegalArgumentException.class, () -> new TextStyle(null, TextStyle.MIN_SIZE - 1, false, false, null));
        assertThrows(IllegalArgumentException.class, () -> new TextStyle(null, TextStyle.MAX_SIZE + 1, false, false, null));
    }

    @Test
    void 색은_rrggbb_또는_기본색() {
        assertEquals("#abcdef", new TextStyle(null, 13, false, false, "#ABCDEF").color());
        assertThrows(IllegalArgumentException.class, () -> new TextStyle(null, 13, false, false, "navy"));
        assertThrows(IllegalArgumentException.class, () -> new ColorOptions(null, null, null, null, null, "green"));
    }
}
