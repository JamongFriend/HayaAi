package io.github.JamongFriend.HayaAi.calendar.domain.setting;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 요일 묶음 ↔ "SATURDAY,SUNDAY".
 *
 * 요일마다 행을 두는 별도 테이블(@ElementCollection) 대신 컬럼 하나로 둔 이유:
 * 설정은 늘 통째로 읽고 쓰고, "토요일이 쉬는 날인 설정 찾기" 같은 조회가 없다.
 */
@Converter
public class DayOfWeekSetConverter implements AttributeConverter<Set<DayOfWeek>, String> {

    @Override
    public String convertToDatabaseColumn(Set<DayOfWeek> days) {
        return days == null ? null : days.stream().sorted().map(DayOfWeek::name).collect(Collectors.joining(","));
    }

    @Override
    public Set<DayOfWeek> convertToEntityAttribute(String column) {
        if (column == null) {
            return null;
        }
        return Arrays.stream(column.split(","))
                .filter(name -> !name.isBlank())   // 쉬는 요일이 없으면 빈 문자열
                .map(DayOfWeek::valueOf)
                .collect(Collectors.toUnmodifiableSet());
    }
}
