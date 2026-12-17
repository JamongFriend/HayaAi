package io.github.JamongFriend.HayaAi.auth.infrastructure;

import io.github.JamongFriend.HayaAi.auth.application.AccessToken;
import io.github.JamongFriend.HayaAi.auth.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.ISSUER;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.JWT_SECRET;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 액세스 토큰 발급: 만든 토큰을 같은 키로 직접 열어서 내용을 확인한다 */
class JwtProviderTest {

	private static final Duration TTL = Duration.ofMinutes(30);

	private final JwtProperties properties = new JwtProperties(JWT_SECRET, ISSUER, TTL);
	private final JwtProvider provider = new JwtProvider(properties);
	private final SecretKey key = Keys.hmacShaKeyFor(properties.secretBytes());

	private Claims parse(String token, SecretKey verifyKey) {
		return Jwts.parser().verifyWith(verifyKey).build().parseSignedClaims(token).getPayload();
	}

	@Test
	void 헤더_내용_서명_세_조각의_HS256_토큰을_만든다() {
		AccessToken token = provider.createAccessToken(USERNAME);

		String[] parts = token.value().split("\\.");
		assertThat(parts).hasSize(3);
		String header = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
		assertThat(header).contains("\"alg\":\"HS256\"");
	}

	@Test
	void 발급자_주인_발급시각_만료시각을_담는다() {
		AccessToken token = provider.createAccessToken(USERNAME);

		Claims claims = parse(token.value(), key);
		assertThat(claims.getIssuer()).isEqualTo(ISSUER);
		assertThat(claims.getSubject()).isEqualTo(USERNAME);
		assertThat(Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant())).isEqualTo(TTL);
	}

	@Test
	void 돌려준_만료시각은_토큰_안의_exp와_같고_초_단위다() {
		AccessToken token = provider.createAccessToken(USERNAME);

		Claims claims = parse(token.value(), key);
		assertThat(token.expiresAt()).isEqualTo(claims.getExpiration().toInstant());
		assertThat(token.expiresAt()).isEqualTo(token.expiresAt().truncatedTo(ChronoUnit.SECONDS));
	}

	@Test
	void 만료시각은_지금부터_유효시간_뒤다() {
		Instant before = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		AccessToken token = provider.createAccessToken(USERNAME);
		Instant after = Instant.now();

		assertThat(token.expiresAt()).isBetween(before.plus(TTL), after.plus(TTL));
	}

	@Test
	void 내용에_비밀번호_같은_값은_없다() {
		AccessToken token = provider.createAccessToken(USERNAME);

		assertThat(parse(token.value(), key).keySet()).containsExactlyInAnyOrder("iss", "sub", "iat", "exp");
	}

	@Test
	void 다른_키로는_서명_검증에_실패한다() {
		AccessToken token = provider.createAccessToken(USERNAME);
		SecretKey otherKey = Keys.hmacShaKeyFor("another-secret-key-of-32-bytes!!".getBytes(StandardCharsets.UTF_8));

		assertThatThrownBy(() -> parse(token.value(), otherKey)).isInstanceOf(SignatureException.class);
	}

	// ── 검증 ──

	@Test
	void 우리가_발급한_토큰이면_주인_아이디를_돌려준다() {
		AccessToken token = provider.createAccessToken(USERNAME);

		assertThat(provider.verifyAccessToken(token.value())).contains(USERNAME);
	}

	@Test
	void 다른_키로_서명한_토큰은_거부한다() {
		JwtProperties otherProperties = new JwtProperties(
				Base64.getEncoder().encodeToString("another-secret-key-of-32-bytes!!".getBytes(StandardCharsets.UTF_8)),
				ISSUER, TTL);
		AccessToken forged = new JwtProvider(otherProperties).createAccessToken(USERNAME);

		assertThat(provider.verifyAccessToken(forged.value())).isEmpty();
	}

	@Test
	void 서명을_한_글자라도_바꾸면_거부한다() {
		String token = provider.createAccessToken(USERNAME).value();
		char last = token.charAt(token.length() - 1);
		String tampered = token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A');

		assertThat(provider.verifyAccessToken(tampered)).isEmpty();
	}

	@Test
	void 내용을_바꾸면_서명이_맞지_않아_거부한다() {
		String[] parts = provider.createAccessToken(USERNAME).value().split("\\.");
		String otherPayload = Base64.getUrlEncoder().withoutPadding()
				.encodeToString("{\"iss\":\"hayaai\",\"sub\":\"admin\",\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));

		assertThat(provider.verifyAccessToken(parts[0] + "." + otherPayload + "." + parts[2])).isEmpty();
	}

	@Test
	void 만료된_토큰은_거부한다() {
		Instant past = Instant.now().minus(Duration.ofHours(1));
		String expired = Jwts.builder()
				.issuer(ISSUER).subject(USERNAME)
				.issuedAt(java.util.Date.from(past.minus(TTL)))
				.expiration(java.util.Date.from(past))
				.signWith(key).compact();

		assertThat(provider.verifyAccessToken(expired)).isEmpty();
	}

	@Test
	void 발급자가_다르면_거부한다() {
		String otherIssuer = Jwts.builder()
				.issuer("someone-else").subject(USERNAME)
				.expiration(java.util.Date.from(Instant.now().plus(TTL)))
				.signWith(key).compact();

		assertThat(provider.verifyAccessToken(otherIssuer)).isEmpty();
	}

	@Test
	void 서명_없는_토큰은_거부한다() {
		String unsigned = Jwts.builder()
				.issuer(ISSUER).subject(USERNAME)
				.expiration(java.util.Date.from(Instant.now().plus(TTL)))
				.compact();   // alg: none

		assertThat(provider.verifyAccessToken(unsigned)).isEmpty();
	}

	@Test
	void 주인이_없는_토큰은_거부한다() {
		String noSubject = Jwts.builder()
				.issuer(ISSUER)
				.expiration(java.util.Date.from(Instant.now().plus(TTL)))
				.signWith(key).compact();

		assertThat(provider.verifyAccessToken(noSubject)).isEmpty();
	}

	@Test
	void 비었거나_깨진_문자열은_예외_없이_거부한다() {
		assertThat(provider.verifyAccessToken(null)).isEmpty();
		assertThat(provider.verifyAccessToken("")).isEmpty();
		assertThat(provider.verifyAccessToken("   ")).isEmpty();
		assertThat(provider.verifyAccessToken("not-a-jwt")).isEmpty();
		assertThat(provider.verifyAccessToken("a.b.c")).isEmpty();
	}
}
