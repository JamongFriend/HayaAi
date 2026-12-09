package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * 캘린더 항목 유스케이스. 캘린더 화면(REST API, 다음 단계)과 아이(LLM 도구)가 같은 서비스를 쓴다.
 * 아이를 전혀 모르므로 캘린더 전용 앱에서도 그대로 동작한다.
 */
@Service
@Transactional(readOnly = true)
public class CalendarEntryService {

    private final CalendarEntryRepository repository;

    public CalendarEntryService(CalendarEntryRepository repository) {
        this.repository = repository;
    }

    /** 특정일의 항목 */
    public List<CalendarEntry> findByDate(LocalDate date) {
        return findBetween(date, date);
    }

    /** 한 번에 조회할 수 있는 최대 기간. 월간 달력은 앞뒤 주 포함 최대 6주(42일)라 충분하고, 과도한 조회를 막는다 */
    static final int MAX_RANGE_DAYS = 366;

    /** 기간의 항목 (양 끝 포함). 월간 달력 한 화면을 그릴 때 사용 */
    public List<CalendarEntry> findBetween(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("시작일과 종료일은 필수입니다");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("시작일이 종료일보다 늦습니다: " + from + " ~ " + to);
        }
        if (from.plusDays(MAX_RANGE_DAYS).isBefore(to)) {
            throw new IllegalArgumentException("조회 기간은 최대 " + MAX_RANGE_DAYS + "일입니다");
        }
        return repository.findByDateBetweenOrderByDateAscTimeAscIdAsc(from, to);
    }

    /** 완료하지 않은 항목 전체 (지난 날짜 포함) */
    public List<CalendarEntry> findPending() {
        return repository.findByDoneFalseOrderByDateAscTimeAscIdAsc();
    }

    @Transactional
    public CalendarEntry add(LocalDate date, LocalTime time, String content) {
        return repository.save(new CalendarEntry(date, time, content));
    }

    /** 완료 처리. 해당 id가 없으면 빈 값 */
    @Transactional
    public Optional<CalendarEntry> complete(Long id) {
        Optional<CalendarEntry> entry = repository.findById(id);
        entry.ifPresent(CalendarEntry::complete);   // 트랜잭션 안이라 변경 감지로 저장됨
        return entry;
    }

    /** 완료 취소 (체크 해제) */
    @Transactional
    public Optional<CalendarEntry> reopen(Long id) {
        Optional<CalendarEntry> entry = repository.findById(id);
        entry.ifPresent(CalendarEntry::reopen);
        return entry;
    }

    /** 내용, 날짜, 시각 수정 */
    @Transactional
    public Optional<CalendarEntry> update(Long id, LocalDate date, LocalTime time, String content) {
        Optional<CalendarEntry> entry = repository.findById(id);
        entry.ifPresent(e -> {
            e.changeContent(content);
            e.reschedule(date, time);
        });
        return entry;
    }

    /** 삭제. 삭제했으면 true */
    @Transactional
    public boolean delete(Long id) {
        if (!repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        return true;
    }
}
