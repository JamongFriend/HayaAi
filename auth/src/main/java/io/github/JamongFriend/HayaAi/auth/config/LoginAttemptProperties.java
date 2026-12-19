package io.github.JamongFriend.HayaAi.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * 로그인 시도 제한 설정. 실행 앱 application.yml 의 haya.auth.login-attempt.*
 *
 * - maxAttempts: window 안에 허용하는 시도 횟수 (성공하면 다시 0부터)
 * - window: 첫 시도부터 세는 기간. 이 기간이 끝나면 다시 시도할 수 있다
 */
@ConfigurationProperties(prefix = "haya.auth.login-attempt")
public record LoginAttemptProperties(@DefaultValue("5") int maxAttempts, @DefaultValue("15m") Duration window) {

	public LoginAttemptProperties {
		if (maxAttempts < 1) {
			throw new IllegalStateException("로그인 시도 횟수(haya.auth.login-attempt.max-attempts)는 1 이상이어야 합니다");
		}
		if (window == null || window.isNegative() || window.isZero()) {
			throw new IllegalStateException("로그인 시도 제한 기간(haya.auth.login-attempt.window)은 0보다 커야 합니다");
		}
	}
}
