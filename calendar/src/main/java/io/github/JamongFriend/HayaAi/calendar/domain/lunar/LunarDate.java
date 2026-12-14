package io.github.JamongFriend.HayaAi.calendar.domain.lunar;

import com.ibm.icu.util.ChineseCalendar;
import com.ibm.icu.util.DangiCalendar;
import com.ibm.icu.util.TimeZone;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 음력 날짜 (한국 음력). 양력 날짜에서 계산하는 값 객체라 저장하지 않는다.
 *
 * 계산은 ICU4J 의 DangiCalendar(단기력 = 한국 음력)에 맡긴다. 직접 표를 두지 않은 이유:
 * 음력은 천문 계산(달의 삭, 24절기)으로 정해져 손으로 관리하기 어렵고, 중국 음력과는 기준 시간(UTC+8 / UTC+9) 차이로
 * 가끔 하루가 어긋난다 → 한국 기준으로 계산해 주는 검증된 라이브러리를 쓴다.
 *
 * 쓰임: 달력의 음력 표시, 음력 반복 일정(음력 생일 등)
 *
 * @param year      음력 연도 (양력 1~2월은 전년도 음력일 수 있다)
 * @param month     1~12
 * @param day       1~30
 * @param leapMonth 윤달인지 (예: 2025 년 윤6월)
 */
public record LunarDate(int year, int month, int day, boolean leapMonth) {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    public static LunarDate of(LocalDate solar) {
        DangiCalendar calendar = new DangiCalendar();
        calendar.setTimeZone(TimeZone.getTimeZone("Asia/Seoul"));
        // 그날 정오로 맞춘다 (자정 경계에서 하루 어긋나는 일이 없게)
        calendar.setTimeInMillis(solar.atTime(12, 0).atZone(SEOUL).toInstant().toEpochMilli());

        int month = calendar.get(ChineseCalendar.MONTH) + 1; // ICU 는 0부터
        int day = calendar.get(ChineseCalendar.DAY_OF_MONTH);
        boolean leap = calendar.get(ChineseCalendar.IS_LEAP_MONTH) == 1;
        // 음력은 양력보다 늦다: 음력 달이 양력 달보다 크면(양력 1월 = 음력 11·12월) 음력으로는 아직 전년도
        int year = month > solar.getMonthValue() ? solar.getYear() - 1 : solar.getYear();
        return new LunarDate(year, month, day, leap);
    }

    /**
     * 양력 날짜의 years 년 뒤 같은 음력 날짜(양력으로).
     *
     * 같은 음력 날짜는 해마다 양력으로 한 달 안쪽에서만 움직인다 → 양력 같은 날 앞뒤 35일에서 찾는다.
     * 윤달 날짜는 다음 해에 그 윤달이 거의 없어서 같은 번호의 평달로, 30일은 그 달이 29일까지면 29일로 한다.
     */
    public static LocalDate anniversaryOf(LocalDate solar, int years) {
        if (years == 0) {
            return solar;
        }
        LunarDate origin = of(solar);
        LocalDate lastOfMonth = null;
        LocalDate center = solar.plusYears(years);
        for (LocalDate date = center.minusDays(35); !date.isAfter(center.plusDays(35)); date = date.plusDays(1)) {
            LunarDate lunar = of(date);
            if (lunar.leapMonth || lunar.month != origin.month) {
                continue;
            }
            if (lunar.day == origin.day) {
                return date;
            }
            if (lunar.day == 29) {
                lastOfMonth = date;
            }
        }
        if (origin.day == 30 && lastOfMonth != null) {
            return lastOfMonth;
        }
        throw new IllegalStateException("음력 " + origin.label() + " 의 " + years + "년 뒤 날짜를 찾지 못했습니다");
    }

    /** 달력 칸 표시용: "10.23", 윤달이면 "윤6.1" */
    public String label() {
        return (leapMonth ? "윤" : "") + month + "." + day;
    }
}
