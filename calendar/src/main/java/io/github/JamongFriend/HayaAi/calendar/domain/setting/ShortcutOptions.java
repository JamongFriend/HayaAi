package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.regex.Pattern;

/**
 * 설정 > 고급 > 단축키 묶음. 캘린더 화면이 앞에 있을 때만 동작한다.
 * 켜고 끄는 것과 키를 따로 저장한다 → 껐다 켜도 정해 둔 키가 남는다.
 *
 * @param toggleDoneKeys 완료한 항목 보이기/숨기기 (예: "Ctrl+Alt+F")
 * @param saveEditKeys   편집 창 저장하고 닫기
 */
@Embeddable
public record ShortcutOptions(
        @Column(name = "shortcut_toggle_done") boolean toggleDoneEnabled,
        @Column(name = "shortcut_toggle_done_keys", length = 20) String toggleDoneKeys,
        @Column(name = "shortcut_save_edit") boolean saveEditEnabled,
        @Column(name = "shortcut_save_edit_keys", length = 20) String saveEditKeys
) {
    /** Ctrl 이나 Alt 가 꼭 있어야 한다. 글자만이면 일정을 쓰다가 눌린다. 순서를 고정해서 같은 키가 다른 글로 저장되지 않게 한다 */
    private static final Pattern KEYS = Pattern.compile("(Ctrl\\+Alt|Ctrl|Alt)(\\+Shift)?\\+([A-Z0-9]|F[1-9]|F1[0-2])");

    public ShortcutOptions {
        requireKeys(toggleDoneKeys);
        requireKeys(saveEditKeys);
        if (toggleDoneKeys.equals(saveEditKeys)) {
            throw new IllegalArgumentException("두 단축키가 같습니다: " + saveEditKeys);
        }
    }

    private static void requireKeys(String keys) {
        if (keys == null || !KEYS.matcher(keys).matches()) {
            throw new IllegalArgumentException("단축키는 Ctrl 이나 Alt 와 글자·숫자·F1~F12 를 함께 써야 합니다 (예: Ctrl+Alt+F): " + keys);
        }
    }

    public static ShortcutOptions defaults() {
        return new ShortcutOptions(false, "Ctrl+Alt+F", false, "Ctrl+Alt+E");
    }
}
