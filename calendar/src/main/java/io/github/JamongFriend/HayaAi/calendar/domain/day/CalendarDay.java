package io.github.JamongFriend.HayaAi.calendar.domain.day;

import io.github.JamongFriend.HayaAi.calendar.domain.common.ColorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDate;

/**
 * [날짜] 항목이 아니라 "날짜 칸 자체"에 붙는 값. 지금은 배경색 하나.
 *
 * CalendarEntry 와 따로 둔 이유: 배경색은 항목이 하나도 없는 날에도 칠할 수 있다 (예: 휴가 기간을 색으로 표시).
 * 날짜가 곧 식별자라 id 컬럼 없이 date 를 기본키로 쓴다 (하루에 한 행).
 *
 * 꾸밈이 없는 날(배경색 없음)은 행을 만들지 않는다 → 서비스가 배경색을 지우면 행도 지운다.
 *
 * 보강 예정: 공휴일/기념일 표시, 날짜 메모 등 "날짜 칸" 단위의 값
 */
@Entity
public class CalendarDay {

    @Id
    private LocalDate date;

    @Column(length = 7)
    private String backgroundColor;   // #rrggbb, 없으면 기본 배경

    protected CalendarDay() {
    }

    public CalendarDay(LocalDate date, String backgroundColor) {
        if (date == null) {
            throw new IllegalArgumentException("날짜는 필수입니다");
        }
        this.date = date;
        changeBackground(backgroundColor);
    }

    public void changeBackground(String backgroundColor) {
        this.backgroundColor = ColorCode.normalize(backgroundColor);
    }

    /** 꾸밈이 하나도 없는지. true 면 저장할 필요가 없다 */
    public boolean isPlain() {
        return backgroundColor == null;
    }

    public LocalDate getDate() { return date; }
    public String getBackgroundColor() { return backgroundColor; }
}
