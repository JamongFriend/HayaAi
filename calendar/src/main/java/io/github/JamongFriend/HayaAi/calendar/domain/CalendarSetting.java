package io.github.JamongFriend.HayaAi.calendar.domain;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;

/**
 * [캘린더 설정] 캘린더 화면의 사용자 선호값. 개인용 앱이라 행은 하나뿐이다 (id = 1 고정).
 *
 * 구조: 설정 창의 탭/묶음 하나 = @Embedded 값 하나.
 *   - layout  : 캘린더 탭 > 스타일 (LayoutOptions)
 *   - display : 캘린더 탭 > 디스플레이 효과 (DisplayOptions)
 *   - holiday : 캘린더 탭 > 휴일 표시 (HolidayOptions)
 *   - lunar   : 캘린더 탭 > 음력 및 절기 표시 (LunarOptions)
 *   - 예정    : 셀 탭, 글꼴 및 색상 탭, 고급 탭
 * → 화면의 묶음과 저장 구조가 같은 모양이라 항목을 추가할 때 어디에 넣을지 분명하다.
 *
 * 기본값은 defaults() 한 곳에만 있다. DB 에 행이 없으면(처음 실행, 초기화 후) 기본값을 쓴다.
 *
 * 캘린더 모듈에 두는 이유: 캘린더 단독 앱에서도 써야 한다.
 * assistant 의 Setting(시작 시 실행, 알림, 음성 등 비서 설정)과는 다른 것이다.
 */
@Entity
public class CalendarSetting {

    /** 하나뿐인 설정 행의 id */
    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id;

    @Embedded
    private LayoutOptions layout;

    @Embedded
    private DisplayOptions display;

    @Embedded
    private HolidayOptions holiday;

    @Embedded
    private LunarOptions lunar;

    protected CalendarSetting() {
    }

    private CalendarSetting(LayoutOptions layout, DisplayOptions display, HolidayOptions holiday, LunarOptions lunar) {
        this.id = SINGLETON_ID;
        changeLayout(layout);
        changeDisplay(display);
        changeHoliday(holiday);
        changeLunar(lunar);
    }

    public static CalendarSetting defaults() {
        return new CalendarSetting(LayoutOptions.defaults(), DisplayOptions.defaults(), HolidayOptions.defaults(), LunarOptions.defaults());
    }

    /**
     * 묶음을 새로 추가하기 전에 저장된 행을 읽으면 새 묶음의 컬럼이 모두 비어 있고, JPA 는 그 묶음을 null 로 만든다.
     * 그런 묶음은 기본값으로 채운다 → 설정 항목을 늘려도 기존 사용자의 설정 행이 깨지지 않는다 (DB 마이그레이션 없이).
     */
    @PostLoad
    protected void fillMissingGroups() {
        if (layout == null) {
            layout = LayoutOptions.defaults();
        }
        if (display == null) {
            display = DisplayOptions.defaults();
        }
        if (holiday == null) {
            holiday = HolidayOptions.defaults();
        }
        if (lunar == null) {
            lunar = LunarOptions.defaults();
        }
    }

    public void changeLayout(LayoutOptions layout) {
        if (layout == null) {
            throw new IllegalArgumentException("스타일 설정은 필수입니다");
        }
        this.layout = layout;
    }

    public void changeDisplay(DisplayOptions display) {
        if (display == null) {
            throw new IllegalArgumentException("디스플레이 효과 설정은 필수입니다");
        }
        this.display = display;
    }

    public void changeHoliday(HolidayOptions holiday) {
        if (holiday == null) {
            throw new IllegalArgumentException("휴일 표시 설정은 필수입니다");
        }
        this.holiday = holiday;
    }

    public void changeLunar(LunarOptions lunar) {
        if (lunar == null) {
            throw new IllegalArgumentException("음력 및 절기 표시 설정은 필수입니다");
        }
        this.lunar = lunar;
    }

    public Long getId() { return id; }
    public LayoutOptions getLayout() { return layout; }
    public DisplayOptions getDisplay() { return display; }
    public HolidayOptions getHoliday() { return holiday; }
    public LunarOptions getLunar() { return lunar; }
}
