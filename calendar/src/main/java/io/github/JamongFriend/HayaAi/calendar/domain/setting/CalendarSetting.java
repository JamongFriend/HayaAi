package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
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
 *   - cellStyle, cellDisplay, cellBehavior, cellSound : 셀 탭 > 스타일, 표시, 동작, 소리 (Cell...Options)
 *   - calendarFont, entryFont, colors : 글꼴 및 색상 탭 (TextStyle 두 벌, ColorOptions)
 *   - week, restDays, shortcuts : 고급 탭 > 주, 쉬는 날, 단축키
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

    @Embedded
    private CellStyleOptions cellStyle;

    @Embedded
    private CellDisplayOptions cellDisplay;

    @Embedded
    private CellBehaviorOptions cellBehavior;

    @Embedded
    private CellSoundOptions cellSound;

    @Embedded
    @AttributeOverride(name = "family", column = @Column(name = "calendar_font_family", length = TextStyle.MAX_FAMILY_LENGTH))
    @AttributeOverride(name = "size", column = @Column(name = "calendar_font_size"))
    @AttributeOverride(name = "bold", column = @Column(name = "calendar_font_bold"))
    @AttributeOverride(name = "italic", column = @Column(name = "calendar_font_italic"))
    @AttributeOverride(name = "color", column = @Column(name = "calendar_font_color", length = 7))
    private TextStyle calendarFont;

    @Embedded
    @AttributeOverride(name = "family", column = @Column(name = "entry_font_family", length = TextStyle.MAX_FAMILY_LENGTH))
    @AttributeOverride(name = "size", column = @Column(name = "entry_font_size"))
    @AttributeOverride(name = "bold", column = @Column(name = "entry_font_bold"))
    @AttributeOverride(name = "italic", column = @Column(name = "entry_font_italic"))
    @AttributeOverride(name = "color", column = @Column(name = "entry_font_color", length = 7))
    private TextStyle entryFont;

    @Embedded
    private ColorOptions colors;

    @Embedded
    private WeekOptions week;

    @Embedded
    private RestDayOptions restDays;

    @Embedded
    private ShortcutOptions shortcuts;

    protected CalendarSetting() {
    }

    /** 모든 묶음을 갖춘 설정. 화면이 보낸 설정 전체를 저장할 때와 기본값을 만들 때 쓴다 */
    public CalendarSetting(LayoutOptions layout, DisplayOptions display, HolidayOptions holiday, LunarOptions lunar,
                           CellStyleOptions cellStyle, CellDisplayOptions cellDisplay,
                           CellBehaviorOptions cellBehavior, CellSoundOptions cellSound,
                           TextStyle calendarFont, TextStyle entryFont, ColorOptions colors,
                           WeekOptions week, RestDayOptions restDays, ShortcutOptions shortcuts) {
        this.id = SINGLETON_ID;
        changeLayout(layout);
        changeDisplay(display);
        changeHoliday(holiday);
        changeLunar(lunar);
        changeCellStyle(cellStyle);
        changeCellDisplay(cellDisplay);
        changeCellBehavior(cellBehavior);
        changeCellSound(cellSound);
        changeCalendarFont(calendarFont);
        changeEntryFont(entryFont);
        changeColors(colors);
        changeWeek(week);
        changeRestDays(restDays);
        changeShortcuts(shortcuts);
    }

    public static CalendarSetting defaults() {
        return new CalendarSetting(LayoutOptions.defaults(), DisplayOptions.defaults(), HolidayOptions.defaults(), LunarOptions.defaults(),
                CellStyleOptions.defaults(), CellDisplayOptions.defaults(), CellBehaviorOptions.defaults(), CellSoundOptions.defaults(),
                TextStyle.calendarDefaults(), TextStyle.entryDefaults(), ColorOptions.defaults(),
                WeekOptions.defaults(), RestDayOptions.defaults(), ShortcutOptions.defaults());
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
        if (cellStyle == null) {
            cellStyle = CellStyleOptions.defaults();
        }
        if (cellDisplay == null) {
            cellDisplay = CellDisplayOptions.defaults();
        }
        if (cellBehavior == null) {
            cellBehavior = CellBehaviorOptions.defaults();
        }
        if (cellSound == null) {
            cellSound = CellSoundOptions.defaults();
        }
        if (calendarFont == null) {
            calendarFont = TextStyle.calendarDefaults();
        }
        if (entryFont == null) {
            entryFont = TextStyle.entryDefaults();
        }
        if (colors == null) {
            colors = ColorOptions.defaults();
        }
        if (week == null) {
            week = WeekOptions.defaults();
        }
        if (restDays == null) {
            restDays = RestDayOptions.defaults();
        }
        if (shortcuts == null) {
            shortcuts = ShortcutOptions.defaults();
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

    public void changeCellStyle(CellStyleOptions cellStyle) {
        if (cellStyle == null) {
            throw new IllegalArgumentException("셀 스타일 설정은 필수입니다");
        }
        this.cellStyle = cellStyle;
    }

    public void changeCellDisplay(CellDisplayOptions cellDisplay) {
        if (cellDisplay == null) {
            throw new IllegalArgumentException("셀 표시 설정은 필수입니다");
        }
        this.cellDisplay = cellDisplay;
    }

    public void changeCellBehavior(CellBehaviorOptions cellBehavior) {
        if (cellBehavior == null) {
            throw new IllegalArgumentException("셀 동작 설정은 필수입니다");
        }
        this.cellBehavior = cellBehavior;
    }

    public void changeCellSound(CellSoundOptions cellSound) {
        if (cellSound == null) {
            throw new IllegalArgumentException("셀 소리 설정은 필수입니다");
        }
        this.cellSound = cellSound;
    }

    public void changeCalendarFont(TextStyle calendarFont) {
        if (calendarFont == null) {
            throw new IllegalArgumentException("캘린더 글꼴 설정은 필수입니다");
        }
        this.calendarFont = calendarFont;
    }

    public void changeEntryFont(TextStyle entryFont) {
        if (entryFont == null) {
            throw new IllegalArgumentException("항목 글꼴 설정은 필수입니다");
        }
        this.entryFont = entryFont;
    }

    public void changeColors(ColorOptions colors) {
        if (colors == null) {
            throw new IllegalArgumentException("기타 색상 설정은 필수입니다");
        }
        this.colors = colors;
    }

    public void changeWeek(WeekOptions week) {
        if (week == null) {
            throw new IllegalArgumentException("주 설정은 필수입니다");
        }
        this.week = week;
    }

    public void changeRestDays(RestDayOptions restDays) {
        if (restDays == null) {
            throw new IllegalArgumentException("쉬는 날 설정은 필수입니다");
        }
        this.restDays = restDays;
    }

    public void changeShortcuts(ShortcutOptions shortcuts) {
        if (shortcuts == null) {
            throw new IllegalArgumentException("단축키 설정은 필수입니다");
        }
        this.shortcuts = shortcuts;
    }

    public Long getId() { return id; }
    public LayoutOptions getLayout() { return layout; }
    public DisplayOptions getDisplay() { return display; }
    public HolidayOptions getHoliday() { return holiday; }
    public LunarOptions getLunar() { return lunar; }
    public CellStyleOptions getCellStyle() { return cellStyle; }
    public CellDisplayOptions getCellDisplay() { return cellDisplay; }
    public CellBehaviorOptions getCellBehavior() { return cellBehavior; }
    public CellSoundOptions getCellSound() { return cellSound; }
    public TextStyle getCalendarFont() { return calendarFont; }
    public TextStyle getEntryFont() { return entryFont; }
    public ColorOptions getColors() { return colors; }
    public WeekOptions getWeek() { return week; }
    public RestDayOptions getRestDays() { return restDays; }
    public ShortcutOptions getShortcuts() { return shortcuts; }
}
