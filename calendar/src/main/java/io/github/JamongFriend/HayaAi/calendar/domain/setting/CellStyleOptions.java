package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * 설정 > 셀 > 스타일 묶음. LayoutOptions 와 같은 방식 (@Embeddable record, 생성자 검증, 통째 교체).
 *
 * @param marker  항목 앞 표시 (없음 / 번호 / 점)
 * @param cellGap 날짜 칸 사이 간격(px)
 * @param lineGap 칸 안의 항목 사이 간격(px)
 */
@Embeddable
public record CellStyleOptions(
        @Enumerated(EnumType.STRING) @Column(name = "cell_marker", length = 20) EntryMarker marker,
        @Column(name = "cell_gap") int cellGap,
        @Column(name = "cell_line_gap") int lineGap
) {
    public static final int MAX_GAP = 10;

    public CellStyleOptions {
        if (marker == null) {
            throw new IllegalArgumentException("항목 앞 표시는 필수입니다");
        }
        requireGap("칸 간격", cellGap);
        requireGap("줄 간격", lineGap);
    }

    private static void requireGap(String name, int gap) {
        if (gap < 0 || gap > MAX_GAP) {
            throw new IllegalArgumentException(name + "은 0~" + MAX_GAP + " 사이여야 합니다: " + gap);
        }
    }

    public static CellStyleOptions defaults() {
        return new CellStyleOptions(EntryMarker.NUMBER, 2, 0);
    }
}
