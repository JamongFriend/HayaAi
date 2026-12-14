package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * 설정 > 캘린더 > 스타일 묶음. CalendarSetting 테이블의 컬럼 몇 개로 저장된다 (@Embeddable).
 *
 * record 로 만든 이유: 묶음 전체가 하나의 값이라 일부만 바꾸지 않고 새 값으로 통째로 교체한다 (불변).
 * 검증은 생성자에 있어서, 화면에서 오든 DB 에서 읽든 잘못된 조합은 만들어질 수 없다.
 *
 * @param style     보기 방식
 * @param maxRows   변동 월로 이번 달을 볼 때 한 화면에 보이는 줄(주) 수 (스크롤 없음)
 * @param pastWeeks 이때 오늘이 있는 주보다 몇 주 앞부터 보이게 할지
 */
@Embeddable
public record LayoutOptions(
        @Enumerated(EnumType.STRING) @Column(name = "layout_style", length = 20) CalendarStyle style,
        @Column(name = "layout_max_rows") int maxRows,
        @Column(name = "layout_past_weeks") int pastWeeks
) {
    public static final int MIN_ROWS = 3;
    public static final int MAX_ROWS = 10;
    public static final int MAX_PAST_WEEKS = 4;

    public LayoutOptions {
        if (style == null) {
            throw new IllegalArgumentException("보기 방식은 필수입니다");
        }
        if (maxRows < MIN_ROWS || maxRows > MAX_ROWS) {
            throw new IllegalArgumentException("최대 행은 " + MIN_ROWS + "~" + MAX_ROWS + " 사이여야 합니다: " + maxRows);
        }
        if (pastWeeks < 0 || pastWeeks > MAX_PAST_WEEKS) {
            throw new IllegalArgumentException("지나간 주 표시는 0~" + MAX_PAST_WEEKS + " 사이여야 합니다: " + pastWeeks);
        }
        if (pastWeeks >= maxRows) {
            // 지나간 주만으로 화면이 다 차면 오늘이 안 보인다
            throw new IllegalArgumentException("지나간 주 표시(" + pastWeeks + ")는 최대 행(" + maxRows + ")보다 작아야 합니다");
        }
    }

    public static LayoutOptions defaults() {
        return new LayoutOptions(CalendarStyle.ROLLING_MONTH, 6, 1);
    }
}
