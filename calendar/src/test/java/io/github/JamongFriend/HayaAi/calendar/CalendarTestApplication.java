package io.github.JamongFriend.HayaAi.calendar;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 테스트 전용 설정 클래스.
 * calendar 는 라이브러리 모듈이라 실행 클래스가 없는데, @WebMvcTest 같은 슬라이스 테스트는
 * 상위 패키지에서 @SpringBootConfiguration 을 찾으므로 테스트 소스에만 하나 둔다.
 */
@SpringBootApplication
public class CalendarTestApplication {
}
