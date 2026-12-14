package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.common.ColorCode;
import io.github.JamongFriend.HayaAi.calendar.domain.day.CalendarDay;
import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarDayRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * "하루" 단위 유스케이스: 날짜 칸 꾸밈(배경색) + 그날 목록을 함께 읽고 저장한다. 팝업 편집기가 쓴다.
 *
 * 항목 규칙(추가/수정/삭제/순서)은 CalendarEntryService.replaceDay 에 그대로 맡기고,
 * 여기서는 배경색을 더해 한 트랜잭션으로 묶기만 한다.
 * replaceDay 도 @Transactional 이지만 기본 전파(REQUIRED)라 이 메서드의 트랜잭션에 합류한다
 * → 배경색 저장이 실패하면 항목 변경도 함께 취소된다.
 */
@Service
@Transactional(readOnly = true)
public class CalendarDayService {

    private final CalendarEntryService entryService;
    private final CalendarDayRepository dayRepository;

    public CalendarDayService(CalendarEntryService entryService, CalendarDayRepository dayRepository) {
        this.entryService = entryService;
        this.dayRepository = dayRepository;
    }

    /** 기간 안의 꾸민 날짜들 (월간 달력 한 화면) */
    public List<CalendarDay> findDecorated(LocalDate from, LocalDate to) {
        CalendarEntryService.requireRange(from, to);
        return dayRepository.findByDateBetweenOrderByDateAsc(from, to);
    }

    /** 하루의 모습 (배경색 + 목록) */
    public DaySnapshot findDay(LocalDate date) {
        CalendarEntryService.requireDate(date);
        // 목록을 먼저 읽는다: 그때 만들어지는 반복 항목은, 이 트랜잭션이 DB 를 읽기 시작하기 전에 커밋돼야 보인다
        List<CalendarEntry> entries = entryService.findByDate(date);
        String background = dayRepository.findById(date).map(CalendarDay::getBackgroundColor).orElse(null);
        return new DaySnapshot(date, background, entries);
    }

    /**
     * 하루를 통째로 저장한다 (팝업에서 ✓).
     *
     * @param backgroundColor 날짜 칸 배경색. null 이면 배경색을 지운다
     * @param lines           그날 목록의 최종 모습 (CalendarEntryService.replaceDay 참고)
     */
    @Transactional
    public DaySnapshot saveDay(LocalDate date, String backgroundColor, List<DayEntryLine> lines) {
        CalendarEntryService.requireDate(date);
        String background = ColorCode.normalize(backgroundColor);   // 잘못된 색이면 항목을 건드리기 전에 거절

        List<CalendarEntry> entries = entryService.replaceDay(date, lines);

        dayRepository.findById(date).ifPresentOrElse(
                day -> {
                    day.changeBackground(background);
                    if (day.isPlain()) {
                        dayRepository.delete(day);   // 꾸밈 없는 날은 행을 남기지 않는다
                    }
                },
                () -> {
                    if (background != null) {
                        dayRepository.save(new CalendarDay(date, background));
                    }
                });

        return new DaySnapshot(date, background, entries);
    }
}
