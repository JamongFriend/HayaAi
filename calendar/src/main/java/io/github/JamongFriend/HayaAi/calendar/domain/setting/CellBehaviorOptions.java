package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 설정 > 셀 > 동작 묶음.
 *
 * 정렬 두 가지는 "보이는 순서"만 바꾼다. 저장된 순서(CalendarEntry.position)는 적은 그대로라서
 * 설정을 끄면 원래 순서로 돌아온다. 그래서 기본값도 꺼짐이다 (적은 순서 유지가 기본 규칙).
 *
 * @param doneToBottom 완료한 항목을 아래로
 * @param sortByTime   시각이 있는 항목을 시각순으로 위에, 없는 항목은 적은 순서대로 그 아래에
 * @param autoHeight   내용이 많은 줄(주)의 칸 높이를 늘려서 다 보이기
 */
@Embeddable
public record CellBehaviorOptions(
        @Column(name = "cell_done_to_bottom") boolean doneToBottom,
        @Column(name = "cell_sort_by_time") boolean sortByTime,
        @Column(name = "cell_auto_height") boolean autoHeight
) {
    public static CellBehaviorOptions defaults() {
        return new CellBehaviorOptions(false, false, false);
    }
}
