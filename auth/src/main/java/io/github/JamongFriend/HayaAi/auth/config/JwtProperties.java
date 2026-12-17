package io.github.JamongFriend.HayaAi.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Base64;

/**
 * JWT 설정. 실행 앱 application.yml 의 haya.auth.jwt.*
 *
 * - secret: 서명 키. Base64 로 적은 32바이트(256비트) 이상의 무작위 값 ← 환경변수 JWT_SECRET
 *           HS256 은 키가 256비트보다 짧으면 안전하지 않다 (jjwt 도 거부한다)
 * - issuer: 발급자 이름. 검증할 때 "우리가 만든 토큰인지" 확인하는 데 쓴다
 * - accessTokenTtl: 액세스 토큰 유효 시간 (yml 에 30m 처럼 단위와 함께)
 *
 * 리프레시 토큰은 JWT 가 아니라서 설정을 RefreshTokenProperties 로 따로 둔다.
 */
@ConfigurationProperties(prefix = "haya.auth.jwt")
public record JwtProperties(String secret, String issuer, Duration accessTokenTtl) {

	private static final int MIN_SECRET_BYTES = 32;

	public JwtProperties {
		if (secret == null || secret.isBlank()) {
			throw new IllegalStateException("JWT 서명 키가 없습니다. 환경변수 JWT_SECRET 을 설정하세요");
		}
		if (decode(secret).length < MIN_SECRET_BYTES) {
			throw new IllegalStateException("JWT 서명 키는 32바이트(256비트) 이상이어야 합니다 (JWT_SECRET)");
		}
		if (issuer == null || issuer.isBlank()) {
			throw new IllegalStateException("JWT 발급자(haya.auth.jwt.issuer)가 없습니다");
		}
		if (accessTokenTtl == null || accessTokenTtl.isNegative() || accessTokenTtl.isZero()) {
			throw new IllegalStateException("액세스 토큰 유효 시간(haya.auth.jwt.access-token-ttl)은 0보다 커야 합니다");
		}
	}

	/** 서명 키의 실제 바이트 */
	public byte[] secretBytes() {
		return decode(secret);
	}

	private static byte[] decode(String base64) {
		try {
			return Base64.getDecoder().decode(base64.trim());
		} catch (IllegalArgumentException e) {
			throw new IllegalStateException("JWT 서명 키(JWT_SECRET)가 Base64 형식이 아닙니다", e);
		}
	}
}
