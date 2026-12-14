package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * 설정 > 셀 > 소리 묶음. 알림 소리는 알림 기능(캘린더 2단계)을 만들 때 추가한다.
 *
 * @param editSaved 하루 목록을 저장했을 때 나는 소리
 */
@Embeddable
public record CellSoundOptions(
        @Enumerated(EnumType.STRING) @Column(name = "cell_edit_sound", length = 20) EditSound editSaved
) {
    public CellSoundOptions {
        if (editSaved == null) {
            throw new IllegalArgumentException("편집 저장 소리는 필수입니다 (없으면 NONE)");
        }
    }

    public static CellSoundOptions defaults() {
        return new CellSoundOptions(EditSound.NONE);
    }
}
