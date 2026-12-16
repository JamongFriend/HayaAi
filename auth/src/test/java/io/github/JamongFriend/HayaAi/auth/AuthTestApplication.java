package io.github.JamongFriend.HayaAi.auth;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 테스트 전용 설정 클래스.
 * auth 는 라이브러리 모듈이라 실행 클래스가 없는데, @SpringBootTest 는
 * 상위 패키지에서 @SpringBootConfiguration 을 찾으므로 테스트 소스에만 하나 둔다. (calendar 의 CalendarTestApplication 과 같음)
 */
@SpringBootApplication
public class AuthTestApplication {
}
