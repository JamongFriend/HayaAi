package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.domain.recurrence.Recurrence;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.CalendarEntryRepository;
import io.github.JamongFriend.HayaAi.calendar.infrastructure.RecurrenceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 반복 일정. 규칙(Recurrence)을 저장하고, 필요한 날짜까지 실제 항목(CalendarEntry)을 만든다.
 *
 * 수정 범위
 * - 하루만: 편집 창에서 보통 항목처럼 고치거나 지운다 (CalendarEntryService.replaceDay). 규칙은 모른다
 * - 그날부터 이후 모두: 여기의 repeat / stopFrom. 지난 항목은 기록이라 건드리지 않는다
 */
@Service
@Transactional(readOnly = true)
public class RecurrenceService {

    /** 반복을 걸 때 미리 만들어 두는 기간 */
    static final int INITIAL_YEARS = 1;

    /** 달력을 넘겨 볼 때 만들어 주는 한계. 먼 미래를 조회하는 요청 하나로 항목이 끝없이 생기는 것을 막는다 */
    static final int MAX_YEARS_AHEAD = 5;

    /** 만든 항목의 순서. 반복 항목은 화면에서 늘 맨 위라 보통 항목과 순서를 다투지 않는다 */
    private static final int GENERATED_POSITION = 1;

    private final RecurrenceRepository recurrences;
    private final CalendarEntryRepository entries;
    private final Clock clock;

    @Autowired
    public RecurrenceService(RecurrenceRepository recurrences, CalendarEntryRepository entries) {
        this(recurrences, entries, Clock.systemDefaultZone());
    }

    RecurrenceService(RecurrenceRepository recurrences, CalendarEntryRepository entries, Clock clock) {
        this.recurrences = recurrences;
        this.entries = entries;
        this.clock = clock;
    }

    /** 항목에 걸린 반복 규칙. 항목이 없거나 반복이 아니면 빈 값 */
    public Optional<Recurrence> findByEntry(Long entryId) {
        return entries.findById(entryId).map(CalendarEntry::getRecurrenceId).flatMap(recurrences::findById);
    }

    /**
     * 앞으로 남은 일정이 있는 반복 전체, 다음 날짜 순. 이미 끝난 반복은 빠진다.
     *
     * 규칙마다 다음 항목을 한 번씩 조회한다(N+1). 개인 일정의 반복은 많아야 수십 개라 단순한 쪽을 골랐다.
     */
    @Transactional
    public List<UpcomingRecurrence> findUpcoming() {
        LocalDate today = LocalDate.now(clock);
        return recurrences.findActiveForUpdate(today).stream()
                .flatMap(rule -> nextEntry(rule, today).map(next -> new UpcomingRecurrence(rule, next)).stream())
                .sorted(Comparator.comparing((UpcomingRecurrence u) -> u.next().getDate()).thenComparing(u -> u.rule().getId()))
                .toList();
    }

    /** 다음 항목. 매년 반복처럼 아직 만들어 두지 않았으면 다음 한 번까지 이어서 만든다 */
    private Optional<CalendarEntry> nextEntry(Recurrence rule, LocalDate today) {
        return findNext(rule, today).or(() -> {
            generate(rule, rule.nextDateToGenerate(today));
            return findNext(rule, today);
        });
    }

    private Optional<CalendarEntry> findNext(Recurrence rule, LocalDate today) {
        return entries.findFirstByRecurrenceIdAndDoneFalseAndDateGreaterThanEqualOrderByDateAscIdAsc(rule.getId(), today);
    }

    /**
     * 시작 날짜를 정해 반복 일정을 새로 만든다.
     *
     * 지난 날짜는 거절한다: 오래전 날짜를 잘못 적으면 오늘까지의 항목이 한꺼번에 생긴다.
     *
     * @return 첫 항목
     */
    @Transactional
    public CalendarEntry create(LocalDate startDate, RecurrenceCommand command) {
        if (startDate != null && startDate.isBefore(LocalDate.now(clock))) {
            throw new IllegalArgumentException("시작 날짜는 오늘부터 고를 수 있습니다: " + startDate);
        }
        CalendarEntry first = new CalendarEntry(startDate, command.content(), GENERATED_POSITION);
        first.changeColor(command.color());
        generate(start(first, command), startDate.plusYears(INITIAL_YEARS));
        return entries.save(first);
    }

    /**
     * 항목에 반복을 걸거나, 이미 반복 항목이면 그날부터 이후를 모두 바꾼다.
     *
     * @return 그날 항목. 해당 id 가 없으면 빈 값
     */
    @Transactional
    public Optional<CalendarEntry> repeat(Long entryId, RecurrenceCommand command) {
        Optional<CalendarEntry> found = entries.findById(entryId);
        found.ifPresent(entry -> {
            entry.changeContent(command.content());
            entry.changeColor(command.color());
            Recurrence rule = Optional.ofNullable(entry.getRecurrenceId())
                    .flatMap(recurrences::findByIdForUpdate)
                    .map(existing -> change(existing, entry, command))
                    .orElseGet(() -> start(entry, command));
            LocalDate today = LocalDate.now(clock);
            LocalDate base = entry.getDate().isAfter(today) ? entry.getDate() : today;
            generate(rule, base.plusYears(INITIAL_YEARS));
        });
        return found;
    }

    private Recurrence start(CalendarEntry entry, RecurrenceCommand command) {
        Recurrence rule = recurrences.save(
                new Recurrence(entry.getDate(), command.frequency(), command.end(), entry.getContent(), entry.getColor()));
        entry.joinRecurrence(rule.getId());
        return rule;
    }

    private Recurrence change(Recurrence rule, CalendarEntry entry, RecurrenceCommand command) {
        boolean restarted = rule.reschedule(entry.getDate(), command.frequency(), command.end());
        rule.changeTemplate(entry.getContent(), entry.getColor());

        for (CalendarEntry later : entries.findByRecurrenceIdAndDateAfter(rule.getId(), entry.getDate())) {
            boolean ended = rule.getLastDate() != null && later.getDate().isAfter(rule.getLastDate());
            if (ended || restarted) {
                if (!later.isDone()) {   // 이미 완료한 것은 기록이라 남긴다
                    entries.delete(later);
                }
            } else {
                later.changeContent(entry.getContent());
                later.changeColor(entry.getColor());
            }
        }
        return rule;
    }

    /**
     * 그날부터 이후의 반복 항목을 모두 지우고 반복을 끝낸다. 지난 항목은 남는다.
     *
     * @return 해당 id 가 있으면 true
     */
    @Transactional
    public boolean stopFrom(Long entryId) {
        Optional<CalendarEntry> found = entries.findById(entryId);
        found.ifPresent(entry -> {
            Long ruleId = entry.getRecurrenceId();
            if (ruleId == null) {
                throw new IllegalArgumentException("반복 항목이 아닙니다: " + entryId);
            }
            recurrences.findByIdForUpdate(ruleId).ifPresent(rule -> rule.endBefore(entry.getDate()));
            entries.deleteAll(entries.findByRecurrenceIdAndDateAfter(ruleId, entry.getDate().minusDays(1)));
        });
        return found.isPresent();
    }

    /**
     * through 까지 보여 줄 반복 항목이 없으면 만든다. 항목을 조회하기 직전에 부른다.
     *
     * 별도 트랜잭션(REQUIRES_NEW)인 이유: 조회 트랜잭션은 읽기 전용이고, 처음 읽은 시점의 데이터만 본다(MySQL REPEATABLE READ).
     * 만들기를 먼저 커밋해 두면 이어지는 조회가 새 항목을 볼 수 있다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generateThrough(LocalDate through) {
        LocalDate limit = LocalDate.now(clock).plusYears(MAX_YEARS_AHEAD);
        LocalDate target = through.isBefore(limit) ? through : limit;
        if (recurrences.existsToGenerate(target)) {
            recurrences.findToGenerateForUpdate(target).forEach(rule -> generate(rule, target));
        }
    }

    private void generate(Recurrence rule, LocalDate through) {
        LocalDate generatedUntil = rule.getGeneratedUntil();
        List<LocalDate> dates = rule.takeDatesThrough(through);
        if (dates.isEmpty()) {
            return;
        }
        // 완료해서 남겨 둔 항목과 겹치는 날은 건너뛴다
        Set<LocalDate> taken = entries.findByRecurrenceIdAndDateAfter(rule.getId(), generatedUntil).stream()
                .map(CalendarEntry::getDate)
                .collect(Collectors.toSet());
        entries.saveAll(dates.stream()
                .filter(date -> !taken.contains(date))
                .map(date -> newEntry(rule, date))
                .toList());
    }

    private static CalendarEntry newEntry(Recurrence rule, LocalDate date) {
        CalendarEntry entry = new CalendarEntry(date, rule.getContent(), GENERATED_POSITION);
        entry.changeColor(rule.getColor());
        entry.joinRecurrence(rule.getId());
        return entry;
    }
}
