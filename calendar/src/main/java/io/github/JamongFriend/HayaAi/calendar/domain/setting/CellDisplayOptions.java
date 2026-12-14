package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 설정 > 셀 > 표시 묶음. 무엇을 보여 줄지만 정하고, 항목 데이터는 건드리지 않는다.
 *
 * @param editorCheckbox 편집 팝업의 줄마다 완료 체크박스
 * @param cellCheckbox   달력 칸의 항목마다 완료 체크박스 (팝업을 열지 않고 완료)
 * @param singleLine     긴 내용을 한 줄로 줄이기 (끄면 줄바꿈해서 다 보인다)
 * @param showDone       완료한 항목도 달력 칸에 보이기
 * @param doneIcon       완료한 항목 앞에 ✓
 */
@Embeddable
public record CellDisplayOptions(
        @Column(name = "cell_editor_checkbox") boolean editorCheckbox,
        @Column(name = "cell_checkbox") boolean cellCheckbox,
        @Column(name = "cell_single_line") boolean singleLine,
        @Column(name = "cell_show_done") boolean showDone,
        @Column(name = "cell_done_icon") boolean doneIcon
) {
    public static CellDisplayOptions defaults() {
        return new CellDisplayOptions(true, false, false, true, true);
    }
}
