package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 셀 탭 설정 규칙 */
class CellOptionsTest {

    @Test
    void 간격은_0에서_최대값까지() {
        assertDoesNotThrow(() -> new CellStyleOptions(EntryMarker.DOT, 0, CellStyleOptions.MAX_GAP));
        assertThrows(IllegalArgumentException.class, () -> new CellStyleOptions(EntryMarker.DOT, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new CellStyleOptions(EntryMarker.DOT, 0, CellStyleOptions.MAX_GAP + 1));
    }

    @Test
    void 항목_앞_표시와_소리는_비울_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> new CellStyleOptions(null, 2, 0));
        assertThrows(IllegalArgumentException.class, () -> new CellSoundOptions(null));
    }

    @Test
    void 기본값은_적은_순서를_바꾸지_않는다() {
        assertFalse(CellBehaviorOptions.defaults().doneToBottom());
        assertFalse(CellBehaviorOptions.defaults().sortByTime());
    }
}
