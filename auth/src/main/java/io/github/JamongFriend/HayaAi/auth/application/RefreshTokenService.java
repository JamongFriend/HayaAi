package io.github.JamongFriend.HayaAi.auth.application;

import io.github.JamongFriend.HayaAi.auth.config.RefreshTokenProperties;
import io.github.JamongFriend.HayaAi.auth.domain.RefreshToken;
import io.github.JamongFriend.HayaAi.auth.infrastructure.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * 리프레시 토큰 발급 · rotation · 폐기.
 *
 * 토큰 = SecureRandom 32바이트(256비트)를 URL-safe Base64 로 적은 문자열. JWT 가 아니다:
 * 어차피 DB 에서 찾아 상태(사용·폐기)를 확인해야 하므로 서명이나 내용이 필요 없다.
 * DB 에는 SHA-256 해시만 저장한다. BCrypt 같은 느린 해시가 필요 없는 이유: 비밀번호와 달리 사람이 고른 값이 아니라
 * 256비트 무작위라서 대입으로 맞힐 수 없고, 해시로 바로 찾아야 하기 때문이다 (BCrypt 는 매번 결과가 달라 조회가 안 된다).
 *
 * 실패를 예외가 아니라 Optional.empty() 로 돌려주는 이유: 재사용을 감지하면 family 를 폐기한 "다음에" 실패를 알려야 한다.
 * 예외를 던지면 @Transactional 이 롤백해서 폐기까지 취소된다.
 */
@Service
public class RefreshTokenService {

	private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
	private static final int TOKEN_BYTES = 32;

	private final RefreshTokenRepository repository;
	private final Duration ttl;
	private final Clock clock;
	private final SecureRandom random = new SecureRandom();

	@Autowired
	public RefreshTokenService(RefreshTokenRepository repository, RefreshTokenProperties properties) {
		this(repository, properties, Clock.systemUTC());
	}

	/** 테스트에서 시각을 정하려고 Clock 을 받는다 (calendar 의 SpecialDayService 와 같은 방식) */
	RefreshTokenService(RefreshTokenRepository repository, RefreshTokenProperties properties, Clock clock) {
		this.repository = repository;
		this.ttl = properties.ttl();
		this.clock = clock;
	}

	/** 로그인 성공 때: 새 family(= 이 기기의 로그인)를 시작한다 */
	@Transactional
	public IssuedRefreshToken issue(String username) {
		return issueInFamily(UUID.randomUUID().toString(), username, clock.instant());
	}

	/**
	 * 토큰을 쓰고 같은 family 의 새 토큰을 받는다.
	 *
	 * @return 실패면 비어 있다 (없는 토큰, 만료, 폐기, 재사용). 응답에서 이유를 구분하지 않는다
	 */
	@Transactional
	public Optional<RotatedRefreshToken> rotate(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			return Optional.empty();
		}
		Optional<RefreshToken> found = repository.findForUpdateByTokenHash(hash(rawToken));
		if (found.isEmpty()) {
			return Optional.empty();
		}
		RefreshToken token = found.get();
		Instant now = clock.instant();

		if (token.isUsed()) {
			// 이미 새 토큰과 바꿔 준 토큰이 또 왔다 = 원문이 두 곳(사용자, 공격자)에 있다.
			// 누가 진짜인지 알 수 없으므로 그 family 전체를 폐기 → 양쪽 모두 다시 로그인해야 한다
			int revoked = repository.revokeFamily(token.getFamilyId(), now);
			log.warn("사용한 리프레시 토큰이 다시 왔습니다. 로그인 묶음을 폐기합니다 (user={}, family={}, 폐기 {}개)",
					token.getUsername(), token.getFamilyId(), revoked);
			return Optional.empty();
		}
		if (!token.isUsable(now)) {
			return Optional.empty();   // 만료 또는 폐기 (로그아웃·도난 감지 후)
		}

		token.markUsed(now);   // 변경 감지로 커밋 때 UPDATE
		IssuedRefreshToken next = issueInFamily(token.getFamilyId(), token.getUsername(), now);
		return Optional.of(new RotatedRefreshToken(token.getUsername(), next));
	}

	/**
	 * 로그아웃: 이 토큰의 family(이 기기의 로그인)를 폐기한다. 다른 기기의 로그인은 유지된다.
	 * 없거나 이미 폐기된 토큰이어도 조용히 끝난다 → 로그아웃은 몇 번을 불러도 결과가 같다
	 */
	@Transactional
	public void revoke(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			return;
		}
		repository.findByTokenHash(hash(rawToken))
				.ifPresent(token -> repository.revokeFamily(token.getFamilyId(), clock.instant()));
	}

	private IssuedRefreshToken issueInFamily(String familyId, String username, Instant now) {
		String raw = newRawToken();
		RefreshToken saved = repository.save(RefreshToken.issue(hash(raw), familyId, username, now, ttl));
		return new IssuedRefreshToken(raw, saved.getExpiresAt());
	}

	private String newRawToken() {
		byte[] bytes = new byte[TOKEN_BYTES];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/** SHA-256 → 16진수 64자 (RefreshToken.tokenHash 컬럼 길이와 같다) */
	static String hash(String rawToken) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 을 쓸 수 없습니다", e);   // 모든 JVM 이 지원해야 하는 알고리즘이라 일어나지 않는다
		}
	}
}
