package io.github.JamongFriend.HayaAi.calendar.application;

import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayKind;

import java.time.LocalDate;
import java.util.List;

/**
 * 특일(공휴일, 24절기)을 어디서 받아 오는지 (외부 API 등). 서비스는 이 인터페이스만 안다
 * → 구현(공공데이터 API)을 바꾸거나 테스트에서 가짜로 바꿔 끼우기 쉽다. 구현은 infrastructure 에 있다.
 */
public interface SpecialDaySource {

    /** 받아 올 준비가 됐는지 (API 키 설정 등). false 면 서비스가 호출하지 않는다 */
    boolean isAvailable();

    /**
     * 그 해의 특일 전체 (모든 종류).
     *
     * @throws SpecialDaySourceException 받아 오지 못했을 때 (네트워크, 키 오류, 응답 형식 오류). 일부 종류만 받은 채로 돌려주지 않는다
     */
    List<Entry> fetchYear(int year);

    record Entry(LocalDate date, String name, SpecialDayKind kind) {
    }

    class SpecialDaySourceException extends RuntimeException {
        public SpecialDaySourceException(String message) {
            super(message);
        }

        public SpecialDaySourceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
