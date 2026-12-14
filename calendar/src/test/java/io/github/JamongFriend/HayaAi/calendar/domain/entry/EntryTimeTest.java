package io.github.JamongFriend.HayaAi.calendar.domain.entry;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** 내용 속 시각 표기를 읽는 정규식 규칙 */
class EntryTimeTest {

    @Test
    void 시작_시각만_적은_경우() {
        EntryTime time = EntryTime.findIn("팀 회의 (15:00)").orElseThrow();

        assertEquals(LocalTime.of(15, 0), time.start());
        assertNull(time.end());
    }

    @Test
    void 시작과_끝을_적은_경우() {
        EntryTime time = EntryTime.findIn("알바 (17:30 - 20:30)").orElseThrow();

        assertEquals(LocalTime.of(17, 30), time.start());
        assertEquals(LocalTime.of(20, 30), time.end());
    }

    @Test
    void 물결_구분자와_공백_없는_표기와_한_자리_시도_읽는다() {
        assertEquals(new EntryTime(LocalTime.of(9, 0), LocalTime.of(10, 0)),
                EntryTime.findIn("운동(9:00~10:00)").orElseThrow());
    }

    @Test
    void 괄호가_없으면_시각이_아니다() {
        assertEquals(Optional.empty(), EntryTime.findIn("15:00 회의"));
        assertEquals(Optional.empty(), EntryTime.findIn("어벤져스 둠스데이 개봉일"));
    }

    @Test
    void 범위를_벗어난_시각은_건너뛰고_다음_시각을_찾는다() {
        EntryTime time = EntryTime.findIn("(25:00) 은 오타, 진짜는 (14:00)").orElseThrow();

        assertEquals(LocalTime.of(14, 0), time.start());
    }

    @Test
    void 밤을_넘기는_일정도_허용한다() {
        EntryTime time = EntryTime.findIn("야간 근무 (22:00 - 02:00)").orElseThrow();

        assertEquals(LocalTime.of(2, 0), time.end());
    }

    @Test
    void 표기로_되돌리기() {
        assertEquals("(15:00)", new EntryTime(LocalTime.of(15, 0), null).label());
        assertEquals("(09:00 - 10:30)", new EntryTime(LocalTime.of(9, 0), LocalTime.of(10, 30)).label());
    }
}
