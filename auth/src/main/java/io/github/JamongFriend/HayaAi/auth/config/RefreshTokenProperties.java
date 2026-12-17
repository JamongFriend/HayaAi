package io.github.JamongFriend.HayaAi.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * 리프레시 토큰 설정. 실행 앱 application.yml 의 haya.auth.refresh-token.*
 *
 * JwtProperties 와 나눈 이유: 리프레시 토큰은 JWT 가 아니라 무작위 문자열이다 (서명 키·발급자를 쓰지 않는다).
 *
 * - ttl: 유효 시간. rotation 할 때마다 새 토큰이 다시 이만큼 유효하다 → 이 기간 안에 한 번이라도 쓰면 로그인이 유지된다
 */
@ConfigurationProperties(prefix = "haya.auth.refresh-token")
public record RefreshTokenProperties(@DefaultValue("60d") Duration ttl) {

	public RefreshTokenProperties {
		if (ttl == null || ttl.isNegative() || ttl.isZero()) {
			throw new IllegalStateException("리프레시 토큰 유효 시간(haya.auth.refresh-token.ttl)은 0보다 커야 합니다");
		}
	}
}
