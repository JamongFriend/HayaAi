package io.github.JamongFriend.HayaAi.auth.infrastructure;

import io.github.JamongFriend.HayaAi.auth.application.AccessToken;
import io.github.JamongFriend.HayaAi.auth.application.AccessTokenProvider;
import io.github.JamongFriend.HayaAi.auth.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/**
 * JWT 액세스 토큰을 만들고 (HS256 서명) 검증한다. 검증은 JWT 필터가 요청마다 부른다.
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

	@Override
	public Optional<String> verifyAccessToken(String token) {
		if (token == null || token.isBlank()) {
			return Optional.empty();
		}
		try {
			// verifyWith: 서명을 반드시 검사한다 → 서명 없는 토큰(alg: none)이나 다른 키로 만든 토큰은 거부
			// parseSignedClaims: exp 가 지났으면 ExpiredJwtException
			// requireIssuer: 다른 서비스가 같은 키로 만든 토큰이 섞여 들어와도 거부
			Claims claims = Jwts.parser()
					.verifyWith(key)
					.requireIssuer(issuer)
					.build()
					.parseSignedClaims(token)
					.getPayload();
			return Optional.ofNullable(claims.getSubject()).filter(subject -> !subject.isBlank());
		} catch (JwtException | IllegalArgumentException e) {
			// jjwt 예외는 여기서 끝낸다 → application·필터는 jjwt 를 모른다
			// 어떤 이유로 실패했는지는 응답에 알리지 않는다 (공격자에게 힌트가 되므로)
			return Optional.empty();
		}
	}
}
