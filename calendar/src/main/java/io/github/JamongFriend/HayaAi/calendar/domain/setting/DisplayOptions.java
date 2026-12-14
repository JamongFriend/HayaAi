package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 설정 > 캘린더 > 디스플레이 효과 묶음. LayoutOptions 와 같은 방식 (@Embeddable record, 생성자 검증, 통째 교체).
 *
 * @param monthGap     월 간격: 달이 바뀌는 곳에서 줄을 끊는다 (계단 모양). 끄면 주가 끊김 없이 이어진다. 변동 월에서만 차이가 있다
 * @param weekNumbers  주 번호: 줄 왼쪽에 그 해의 몇 번째 주인지 표시
 * @param shadow       그림자: 칸 아래 그림자
 * @param glass        유리 효과: 칸 뒤 배경을 흐리게 (바탕화면 투명 창에서 잘 보인다)
 * @param transparency 투명도(%): 칸 배경이 얼마나 비치는지. 0 = 불투명
 */
@Embeddable
public record DisplayOptions(
        @Column(name = "display_month_gap") boolean monthGap,
        @Column(name = "display_week_numbers") boolean weekNumbers,
        @Column(name = "display_shadow") boolean shadow,
        @Column(name = "display_glass") boolean glass,
        @Column(name = "display_transparency") int transparency
) {
    /** 다 비치면 글자를 읽을 수 없어서 상한을 둔다 */
    public static final int MAX_TRANSPARENCY = 90;

    public DisplayOptions {
        if (transparency < 0 || transparency > MAX_TRANSPARENCY) {
            throw new IllegalArgumentException("투명도는 0~" + MAX_TRANSPARENCY + "% 사이여야 합니다: " + transparency);
        }
    }

    /** 지금 화면 모양 그대로 (계단 배치, 칸 배경 약 20% 비침) */
    public static DisplayOptions defaults() {
        return new DisplayOptions(true, false, false, false, 20);
    }
}
