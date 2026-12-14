package io.github.JamongFriend.HayaAi.assistant.presentation;

import io.github.JamongFriend.HayaAi.assistant.application.AssistantTool;
import io.github.JamongFriend.HayaAi.calendar.application.CalendarEntryService;
import io.github.JamongFriend.HayaAi.calendar.domain.entry.CalendarEntry;
import io.github.JamongFriend.HayaAi.calendar.domain.entry.EntryTime;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * 아이(LLM)가 캘린더를 읽고 쓰는 "입구" (사람에게 Controller 가 있다면, LLM에게는 Tools 가 있다).
 *
 * - 데이터의 원본은 calendar 모듈이다. 여기서는 문자열 입력을 검증·변환하고 CalendarEntryService 를 호출만 한다.
 * - 캘린더 화면에서 직접 적은 항목도, 아이에게 말로 추가한 항목도 같은 데이터라서 서로 바로 보인다.
 * - 잘못된 입력은 예외 대신 오류 메시지로 돌려준다 → LLM이 형식을 고쳐서 다시 호출할 수 있다.
 * - 삭제 도구는 일부러 두지 않았다 (LLM 오해로 데이터가 지워지는 위험. 삭제는 캘린더 화면에서)
 *
 * @Tool 의 description 을 보고 LLM이 언제 이 메서드를 부를지 스스로 판단하므로 구체적으로 쓴다.
 */
@Component
public class CalendarTools implements AssistantTool {

    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private static final String TIME_FORMAT = "HH:mm";

    private final CalendarEntryService calendarEntryService;

    public CalendarTools(CalendarEntryService calendarEntryService) {
        this.calendarEntryService = calendarEntryService;
    }

    @Tool(description = "현재 날짜, 요일, 시각을 알려준다. '내일', '이번 주 금요일', '2시간 뒤' 같은 표현을 날짜/시각으로 바꿀 때 먼저 사용한다.")
    public String now() {
        LocalDateTime now = LocalDateTime.now();
        String dayOfWeek = now.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.KOREAN);
        return now.toLocalDate() + " (" + dayOfWeek + ") " + now.format(DateTimeFormatter.ofPattern(TIME_FORMAT));
    }

    @Tool(description = "특정 날짜의 캘린더 항목(할 일, 일정)을 사용자가 적은 순서로 조회한다. 시각은 내용 속 괄호에 있다 (예: 알바 (17:30 - 20:30)). 완료한 항목도 [완료]로 표시되어 포함된다.")
    public String listEntriesOn(@ToolParam(description = "조회할 날짜 (" + DATE_FORMAT + ")") String date) {
        return handle(() -> format(calendarEntryService.findByDate(parseDate(date))));
    }

    @Tool(description = "기간의 캘린더 항목을 날짜별로, 사용자가 적은 순서로 조회한다. '이번 주 일정', '다음 달 할 일' 같은 질문에 사용한다.")
    public String listEntriesBetween(
            @ToolParam(description = "시작 날짜 (" + DATE_FORMAT + "), 포함") String from,
            @ToolParam(description = "끝 날짜 (" + DATE_FORMAT + "), 포함") String to) {
        return handle(() -> format(calendarEntryService.findBetween(parseDate(from), parseDate(to))));
    }

    @Tool(description = "아직 완료하지 않은 캘린더 항목 전체를 날짜 순서로 조회한다. 지난 날짜의 미완료 항목도 포함된다. 매주 하는 일 같은 반복 항목은 오늘까지만 나온다. 오늘의 브리핑, '뭐 남았어?' 같은 질문에 사용한다.")
    public String listPendingEntries() {
        return handle(() -> format(calendarEntryService.findPending()));
    }

    @Tool(description = "캘린더의 그날 목록 끝에 새 항목(할 일 또는 일정)을 추가한다. 날짜는 필수, 시각은 사용자가 말한 경우에만 넣는다.")
    public String addEntry(
            @ToolParam(description = "항목 내용 (예: 팀 회의, 이력서 수정). 시각은 여기에 쓰지 말고 time 에 넣는다") String content,
            @ToolParam(description = "날짜 (" + DATE_FORMAT + ")") String date,
            @ToolParam(description = "시각 (" + TIME_FORMAT + ", 24시간제). 사용자가 시각을 말하지 않았으면 비워 둔다.", required = false) String time) {
        return handle(() -> "추가됨: " + calendarEntryService.add(parseDate(date), withTime(content, parseTime(time))));
    }

    @Tool(description = "항목 번호(id)로 캘린더 항목을 완료 처리한다. 번호를 모르면 먼저 조회 도구로 확인한다.")
    public String completeEntry(@ToolParam(description = "완료할 항목의 id") Long id) {
        return calendarEntryService.complete(id)
                .map(entry -> "완료 처리됨: " + entry)
                .orElse("id " + id + " 에 해당하는 항목이 없음");
    }

    // ---- 변환 / 오류 처리 ----

    private static LocalDate parseDate(String date) {
        if (date == null || date.isBlank()) {
            throw new IllegalArgumentException("날짜가 비어 있음. " + DATE_FORMAT + " 형식으로 넣어야 함");
        }
        return LocalDate.parse(date.strip());
    }

    private static LocalTime parseTime(String time) {
        return (time == null || time.isBlank()) ? null : LocalTime.parse(time.strip());
    }

    /**
     * 캘린더는 시각을 내용 속 괄호로 저장한다 (화면에서 사람이 적는 방식과 같게: "팀 회의 (15:00)").
     * 표기 규칙은 calendar 도메인(EntryTime)이 갖고 있어서, 여기서는 그 표기를 붙이기만 한다.
     */
    private static String withTime(String content, LocalTime time) {
        if (time == null || content == null) {
            return content;   // content 검증(빈 값 등)은 도메인이 한다
        }
        return content.strip() + " " + new EntryTime(time, null).label();
    }

    private static String format(List<CalendarEntry> entries) {
        if (entries.isEmpty()) {
            return "해당하는 항목 없음";
        }
        return String.join("\n", entries.stream().map(CalendarEntry::toString).toList());
    }

    /** 형식 오류와 검증 오류를 LLM이 이해할 수 있는 메시지로 바꾼다 */
    private static String handle(Supplier<String> action) {
        try {
            return action.get();
        } catch (DateTimeException e) {
            return "날짜/시각 형식 오류: 날짜는 " + DATE_FORMAT + ", 시각은 " + TIME_FORMAT + " 형식으로 다시 시도해야 함";
        } catch (IllegalArgumentException e) {
            return "입력 오류: " + e.getMessage();
        }
    }
}
