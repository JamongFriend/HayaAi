package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 캘린더 항목 유스케이스. 캘린더 화면(REST API)과 아이(LLM 도구)가 같은 서비스를 쓴다.
 * 아이를 전혀 모르므로 캘린더 전용 앱에서도 그대로 동작한다.
 */
@Service
@Transactional(readOnly = true)
public class CalendarEntryService {

    /** 한 번에 조회할 수 있는 최대 기간. 월간 달력은 앞뒤 주 포함 최대 6주(42일)라 충분하고, 과도한 조회를 막는다 */
    static final int MAX_RANGE_DAYS = 366;

    /** 하루에 적을 수 있는 최대 줄 수. 한 요청이 너무 커지는 것을 막는다 */
    static final int MAX_ENTRIES_PER_DAY = 100;

    private final CalendarEntryRepository repository;
    private final RecurrenceService recurrenceService;

    public CalendarEntryService(CalendarEntryRepository repository, RecurrenceService recurrenceService) {
        this.repository = repository;
        this.recurrenceService = recurrenceService;
    }

    /** 특정일의 항목 (적은 순서대로) */
    public List<CalendarEntry> findByDate(LocalDate date) {
        recurrenceService.generateThrough(requireDate(date));
        return repository.findByDateOrderByPositionAscIdAsc(date);
    }

    /** 기간의 항목 (양 끝 포함). 월간 달력 한 화면을 그릴 때 사용 */
    public List<CalendarEntry> findBetween(LocalDate from, LocalDate to) {
        requireRange(from, to);
        recurrenceService.generateThrough(to);   // 이 기간에 보일 반복 항목을 먼저 만든다
        return repository.findByDateBetweenOrderByDateAscPositionAscIdAsc(from, to);
    }

    /** 기간 조회 공통 검증 (항목, 날짜 꾸밈 조회가 같은 규칙을 쓴다) */
    static void requireRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("시작일과 종료일은 필수입니다");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("시작일이 종료일보다 늦습니다: " + from + " ~ " + to);
        }
        if (from.plusDays(MAX_RANGE_DAYS).isBefore(to)) {
            throw new IllegalArgumentException("조회 기간은 최대 " + MAX_RANGE_DAYS + "일입니다");
        }
    }

    /** 완료하지 않은 항목 전체 (지난 날짜 포함). 반복 항목은 오늘까지만 */
    public List<CalendarEntry> findPending() {
        LocalDate today = LocalDate.now();
        recurrenceService.generateThrough(today);
        return repository.findPending(today);
    }

    /** 그날 목록의 맨 끝에 한 줄 추가 (아이가 말로 추가할 때, 단건 API) */
    @Transactional
    public CalendarEntry add(LocalDate date, String content) {
        return repository.save(new CalendarEntry(requireDate(date), content, nextPosition(date)));
    }

    /**
     * 하루 목록을 통째로 저장한다 (팝업 편집기에서 ✓ 를 눌렀을 때).
     *
     * lines 가 그날의 "최종 모습"이다:
     * - id 가 없는 줄 → 새 항목
     * - id 가 있는 줄 → 내용, 완료 여부, 글자색, 순서 갱신
     * - 기존 항목 중 lines 에 없는 것 → 삭제 (편집기에서 줄을 지운 것)
     * - 순서는 lines 의 순서 그대로 1, 2, 3...
     *
     * 하나의 트랜잭션이라, 중간에 한 줄이라도 잘못되면(빈 내용, 다른 날짜의 id 등) 전부 취소된다.
     * → 화면에서 저장했는데 절반만 반영되는 일이 없다.
     *
     * @return 저장 후 그날 목록 (적은 순서대로, 새 항목은 id 가 채워져 있다)
     */
    @Transactional
    public List<CalendarEntry> replaceDay(LocalDate date, List<DayEntryLine> lines) {
        requireDate(date);
        if (lines == null) {
            throw new IllegalArgumentException("목록은 필수입니다 (모두 지우려면 빈 목록)");
        }
        if (lines.size() > MAX_ENTRIES_PER_DAY) {
            throw new IllegalArgumentException("하루에 " + MAX_ENTRIES_PER_DAY + "줄까지 적을 수 있습니다");
        }

        Map<Long, CalendarEntry> existing = repository.findByDateOrderByPositionAscIdAsc(date).stream()
                .collect(Collectors.toMap(CalendarEntry::getId, Function.identity()));
        Set<Long> kept = new HashSet<>();
        List<CalendarEntry> result = new ArrayList<>();

        int position = 1;
        for (DayEntryLine line : lines) {
            CalendarEntry entry;
            if (line.id() == null) {
                entry = new CalendarEntry(date, line.content(), position);
            } else {
                entry = existing.get(line.id());
                if (entry == null) {
                    // 다른 날짜의 항목을 끌어와 덮어쓰는 것을 막는다
                    throw new IllegalArgumentException("id " + line.id() + " 는 " + date + " 의 항목이 아닙니다");
                }
                if (!kept.add(line.id())) {
                    throw new IllegalArgumentException("같은 id 가 두 번 들어 있습니다: " + line.id());
                }
                entry.changeContent(line.content());
                entry.moveTo(date, position);
            }
            entry.changeColor(line.color());
            if (line.done()) {
                entry.complete();
            } else {
                entry.reopen();
            }
            result.add(entry);
            position++;
        }

        existing.values().stream()
                .filter(entry -> !kept.contains(entry.getId()))
                .forEach(repository::delete);

        // 기존 항목은 변경 감지로 저장되지만, 새 항목은 save 해야 id 가 생긴다. 둘 다 saveAll 로 한 번에 처리
        return repository.saveAll(result);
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

    /** 내용과 날짜 수정. 날짜가 바뀌면 옮겨 간 날의 목록 끝에 붙는다 */
    @Transactional
    public Optional<CalendarEntry> update(Long id, LocalDate date, String content) {
        requireDate(date);
        Optional<CalendarEntry> entry = repository.findById(id);
        entry.ifPresent(e -> {
            e.changeContent(content);
            if (!e.getDate().equals(date)) {
                e.moveTo(date, nextPosition(date));
            }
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

    /** 그날 목록 끝의 다음 순서. 중간 줄이 지워져 번호가 비어도 겹치지 않게 개수가 아니라 최댓값 + 1 */
    private int nextPosition(LocalDate date) {
        return repository.findFirstByDateOrderByPositionDesc(date)
                .map(last -> last.getPosition() + 1)
                .orElse(1);
    }

    static LocalDate requireDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("날짜는 필수입니다");
        }
        return date;
    }
}
