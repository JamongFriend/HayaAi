package io.github.JamongFriend.HayaAi.calendar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 캘린더 전용 실행 앱 (app-calendar 모듈).
 *
 * calendar 모듈과 같은 패키지(…HayaAi.calendar)에 있으므로 캘린더의 빈·엔티티·리포지토리만 스캔한다.
 * assistant 모듈은 의존성에 없으므로 아이 기능은 이 앱에 포함되지 않는다.
 */
@SpringBootApplication
public class CalendarApplication {

	public static void main(String[] args) {
		SpringApplication.run(CalendarApplication.class, args);
	}
}
