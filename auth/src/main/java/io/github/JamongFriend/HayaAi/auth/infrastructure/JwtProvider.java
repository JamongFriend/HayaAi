package io.github.JamongFriend.HayaAi.auth.infrastructure;

import io.github.JamongFriend.HayaAi.auth.application.AccessToken;
import io.github.JamongFriend.HayaAi.auth.application.AccessTokenProvider;
import io.github.JamongFriend.HayaAi.auth.config.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * JWT 액세스 토큰을 만든다 (HS256 서명). 검증(parse)은 4단계 JWT 필터와 함께 추가한다.
 *
 * 토큰에 담는 것 (claim)
 * - iss: 발급자 (JwtProperties.issuer)
 * - sub: 로그인한 아이디
 * - iat: 발급 시각, exp: 만료 시각
 * 토큰 내용은 Base64 라서 누구나 읽을 수 있다 → 비밀번호 같은 비밀 값은 절대 넣지 않는다.
 * 서명이 위조·변조를 막을 뿐, 내용을 숨기지는 않는다.
 */
@Component
public class JwtProvider implements AccessTokenProvider {

	private final SecretKey key;
	private final String issuer;
	private final Duration accessTokenTtl;

	public JwtProvider(JwtProperties properties) {
		// 키 객체는 한 번만 만든다. 32바이트 키 → jjwt 가 HS256 을 고른다
		this.key = Keys.hmacShaKeyFor(properties.secretBytes());
		this.issuer = properties.issuer();
		this.accessTokenTtl = properties.accessTokenTtl();
	}

	@Override
	public AccessToken createAccessToken(String username) {
		// JWT 의 시각은 초 단위라서 미리 초로 자른다 → 돌려주는 expiresAt 과 토큰 안의 exp 가 정확히 같다
		Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		Instant expiresAt = now.plus(accessTokenTtl);

		String token = Jwts.builder()
				.issuer(issuer)
				.subject(username)
				.issuedAt(Date.from(now))
				.expiration(Date.from(expiresAt))
				.signWith(key)
				.compact();

		return new AccessToken(token, expiresAt);
	}
}
