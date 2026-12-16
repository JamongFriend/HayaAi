package io.github.JamongFriend.HayaAi.calendar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 캘린더 전용 실행 앱 (app-calendar 모듈).
 *
 * 빈 스캔은 상위 패키지(…HayaAi)까지 넓혀서 auth 모듈(…HayaAi.auth)의 SecurityConfig 등도 잡는다.
 * assistant 모듈은 의존성에 없으므로 스캔 범위가 넓어도 아이 기능은 이 앱에 포함되지 않는다.
 * 단, JPA 엔티티·리포지토리 스캔은 여전히 이 클래스의 패키지(…HayaAi.calendar) 기준이다.
 */
@SpringBootApplication(scanBasePackages = "io.github.JamongFriend.HayaAi")
public class CalendarApplication {

	public static void main(String[] args) {
		SpringApplication.run(CalendarApplication.class, args);
	}
}
