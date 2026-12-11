package io.github.JamongFriend.HayaAi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 하야아이 실행 앱 (app-hayaai 모듈).
 *
 * 이 클래스가 io.github.JamongFriend.HayaAi 패키지에 있으므로, 그 하위 패키지인
 * assistant(…HayaAi.assistant)와 calendar(…HayaAi.calendar) 모듈의 빈·엔티티·리포지토리를
 * 별도 설정 없이 모두 스캔한다.
 */
@SpringBootApplication
public class HayaAiApplication {

	public static void main(String[] args) {
		SpringApplication.run(HayaAiApplication.class, args);
	}

}
