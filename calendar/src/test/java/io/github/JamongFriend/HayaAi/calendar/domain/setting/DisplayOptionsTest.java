package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 캘린더 탭 > 디스플레이 효과 설정 규칙 */
class DisplayOptionsTest {

    @Test
    void 기본값은_지금_화면_모양() {
        assertEquals(new DisplayOptions(true, false, false, false, 20), DisplayOptions.defaults());
    }

    @Test
    void 투명도는_0에서_최대값까지() {
        assertDoesNotThrow(() -> new DisplayOptions(true, false, false, false, 0));
        assertDoesNotThrow(() -> new DisplayOptions(true, false, false, false, DisplayOptions.MAX_TRANSPARENCY));
        assertThrows(IllegalArgumentException.class, () -> new DisplayOptions(true, false, false, false, -1));
        assertThrows(IllegalArgumentException.class, () -> new DisplayOptions(true, false, false, false, DisplayOptions.MAX_TRANSPARENCY + 1));
    }
}
