package io.github.JamongFriend.HayaAi.calendar.domain.entry;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 항목 내용 속에 적힌 시각. 예: "알바 (17:30 - 20:30)" → 17:30 ~ 20:30, "회의 (15:00)" → 15:00
 *
 * 사용자는 시각을 따로 입력하지 않고 내용에 괄호로 적는다 (메모장처럼 자유롭게 쓰기 위해).
 * 원본은 내용(content)이고, 시각은 저장할 때 여기서 뽑아 CalendarEntry 의 time/endTime 에 채운다.
 * → 알림, 브리핑, 아이(LLM)는 정규식을 몰라도 시각 필드만 읽으면 된다.
 *
 * 이 규칙을 assistant 가 아니라 calendar 도메인에 둔 이유: 캘린더 단독 앱의 알림도 시각을 알아야 한다.
 *
 * @param start 시작 시각 (필수)
 * @param end   끝 시각 (선택). 밤을 넘기는 일정(22:00 - 02:00)도 있으므로 start 보다 이른 값도 허용한다
 */
public record EntryTime(LocalTime start, LocalTime end) {

    /**
     * (HH:mm) 또는 (HH:mm - HH:mm). 구분자는 - 와 ~ 모두 허용, 괄호 안 공백은 무시.
     * 시는 한 자리도 허용한다: (9:00)
     */
    private static final Pattern PATTERN = Pattern.compile(
            "\\(\\s*(\\d{1,2}):(\\d{2})\\s*(?:[-~]\\s*(\\d{1,2}):(\\d{2})\\s*)?\\)");

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    public EntryTime {
        if (start == null) {
            throw new IllegalArgumentException("시작 시각은 필수입니다");
        }
    }

    /**
     * 내용에서 처음 나오는 올바른 시각을 찾는다. 없으면 빈 값.
     * (25:00) 처럼 범위를 벗어난 값은 시각이 아닌 글자로 보고 건너뛴다.
     */
    public static Optional<EntryTime> findIn(String content) {
        if (content == null) {
            return Optional.empty();
        }
        Matcher matcher = PATTERN.matcher(content);
        while (matcher.find()) {
            Optional<EntryTime> time = toEntryTime(matcher);
            if (time.isPresent()) {
                return time;
            }
        }
        return Optional.empty();
    }

    /** 내용 뒤에 붙일 표기. 예: "(15:00)", "(17:30 - 20:30)" */
    public String label() {
        return "(" + start.format(FORMAT) + (end != null ? " - " + end.format(FORMAT) : "") + ")";
    }

    private static Optional<EntryTime> toEntryTime(Matcher matcher) {
        try {
            LocalTime start = LocalTime.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)));
            LocalTime end = matcher.group(3) == null ? null
                    : LocalTime.of(Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(4)));
            return Optional.of(new EntryTime(start, end));
        } catch (DateTimeException e) {
            return Optional.empty();   // 24시 이상, 60분 이상
        }
    }
}
