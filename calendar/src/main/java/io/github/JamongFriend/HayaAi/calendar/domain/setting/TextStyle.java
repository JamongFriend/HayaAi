package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import io.github.JamongFriend.HayaAi.calendar.domain.common.ColorCode;
import jakarta.persistence.Embeddable;

/**
 * 글자 모양 한 벌 (설정 > 글꼴 및 색상). 캘린더 글꼴과 항목 글꼴이 같은 모양이라 한 타입을 두 번 쓴다.
 * 컬럼 이름이 겹치지 않게 CalendarSetting 에서 @AttributeOverride 로 나눈다.
 *
 * 글꼴은 이름만 저장한다. 그 글꼴이 설치돼 있는지는 검사하지 않는다:
 * 나중에 글꼴을 지우거나 다른 PC 에서 열어도 설정이 깨지지 않고, 화면이 기본 글꼴로 대신 그린다.
 *
 * @param family 글꼴 이름, null 이면 기본 글꼴
 * @param size   크기(px)
 * @param color  글자색 #rrggbb, null 이면 기본색
 */
@Embeddable
public record TextStyle(String family, int size, boolean bold, boolean italic, String color) {

    public static final int MIN_SIZE = 8;
    public static final int MAX_SIZE = 32;
    public static final int MAX_FAMILY_LENGTH = 100;

    public TextStyle {
        family = family == null || family.isBlank() ? null : family.strip();
        if (family != null && family.length() > MAX_FAMILY_LENGTH) {
            throw new IllegalArgumentException("글꼴 이름은 " + MAX_FAMILY_LENGTH + "자까지입니다");
        }
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new IllegalArgumentException("글자 크기는 " + MIN_SIZE + "~" + MAX_SIZE + " 사이여야 합니다: " + size);
        }
        color = ColorCode.normalize(color);
    }

    /** 날짜, 요일, 제목. 지금까지처럼 굵게 */
    public static TextStyle calendarDefaults() {
        return new TextStyle(null, 13, true, false, null);
    }

    /** 칸 안의 항목 */
    public static TextStyle entryDefaults() {
        return new TextStyle(null, 13, false, false, null);
    }
}
