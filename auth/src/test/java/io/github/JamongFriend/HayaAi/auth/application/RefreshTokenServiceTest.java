package io.github.JamongFriend.HayaAi.auth.application;

import io.github.JamongFriend.HayaAi.auth.config.RefreshTokenProperties;
import io.github.JamongFriend.HayaAi.auth.domain.RefreshToken;
import io.github.JamongFriend.HayaAi.auth.infrastructure.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * 리프레시 토큰 서비스: 진짜 저장소(H2) + 움직일 수 있는 시계.
 * 경우의 수(성공, 만료, 폐기, 재사용, 없는 토큰)는 여기서 확인하고, API 통합 테스트는 대표만 본다.
 */
@DataJpaTest
class RefreshTokenServiceTest {

	private static final Duration TTL = Duration.ofDays(60);
	private static final Instant START = Instant.parse("2026-12-17T00:00:00Z");

	/** 테스트가 시각을 앞으로 돌릴 수 있는 시계 */
	private static class TestClock extends Clock {
		Instant now = START;

		void advance(Duration duration) { now = now.plus(duration); }
		@Override public Instant instant() { return now; }
		@Override public ZoneId getZone() { return ZoneOffset.UTC; }
		@Override public Clock withZone(ZoneId zone) { return this; }
	}

	@Autowired
	private RefreshTokenRepository repository;

	private final TestClock clock = new TestClock();
	private RefreshTokenService service;

	@BeforeEach
	void setUp() {
		service = new RefreshTokenService(repository, new RefreshTokenProperties(TTL), clock);
	}

	private RefreshToken stored(IssuedRefreshToken token) {
		return repository.findByTokenHash(RefreshTokenService.hash(token.value())).orElseThrow();
	}

	// ── 발급 ──

	@Test
	void 발급하면_원문은_돌려주고_DB에는_해시만_저장한다() {
		IssuedRefreshToken token = service.issue(USERNAME);

		RefreshToken saved = stored(token);
		assertThat(saved.getTokenHash()).hasSize(64).isNotEqualTo(token.value());
		assertThat(saved.getUsername()).isEqualTo(USERNAME);
		assertThat(token.expiresAt()).isEqualTo(START.plus(TTL));
	}

	@Test
	void 로그인할_때마다_다른_토큰과_새_family를_만든다() {
		IssuedRefreshToken first = service.issue(USERNAME);
		IssuedRefreshToken second = service.issue(USERNAME);

		assertThat(first.value()).isNotEqualTo(second.value());
		assertThat(stored(first).getFamilyId()).isNotEqualTo(stored(second).getFamilyId());
	}

	// ── rotation ──

	@Test
	void 쓰면_같은_family의_새_토큰을_주고_쓴_토큰은_사용됨이_된다() {
		IssuedRefreshToken old = service.issue(USERNAME);
		clock.advance(Duration.ofDays(10));

		RotatedRefreshToken rotated = service.rotate(old.value()).orElseThrow();

		assertThat(rotated.username()).isEqualTo(USERNAME);
		assertThat(rotated.refreshToken().value()).isNotEqualTo(old.value());
		assertThat(stored(old).isUsed()).isTrue();
		assertThat(stored(rotated.refreshToken()).getFamilyId()).isEqualTo(stored(old).getFamilyId());
		// 새 토큰은 지금부터 다시 60일 → 자주 쓰는 기기는 로그인이 풀리지 않는다
		assertThat(rotated.refreshToken().expiresAt()).isEqualTo(clock.now.plus(TTL));
	}

	@Test
	void 사용한_토큰이_다시_오면_실패하고_그_family를_모두_폐기한다() {
		IssuedRefreshToken stolen = service.issue(USERNAME);
		IssuedRefreshToken next = service.rotate(stolen.value()).orElseThrow().refreshToken();

		assertThat(service.rotate(stolen.value())).isEmpty();

		// 정상 사용자가 받은 새 토큰도 폐기돼서, 공격자가 먼저 썼더라도 이어서 쓸 수 없다
		assertThat(stored(next).isRevoked()).isTrue();
		assertThat(service.rotate(next.value())).isEmpty();
	}

	@Test
	void 재사용_감지는_다른_기기의_family에_영향이_없다() {
		IssuedRefreshToken pc = service.issue(USERNAME);
		IssuedRefreshToken phone = service.issue(USERNAME);
		service.rotate(pc.value());

		service.rotate(pc.value());   // 재사용

		assertThat(service.rotate(phone.value())).isPresent();
	}

	@Test
	void 만료된_토큰은_실패한다() {
		IssuedRefreshToken token = service.issue(USERNAME);
		clock.advance(TTL);

		assertThat(service.rotate(token.value())).isEmpty();
	}

	@Test
	void 없거나_빈_토큰은_실패한다() {
		assertThat(service.rotate("no-such-token")).isEmpty();
		assertThat(service.rotate("")).isEmpty();
		assertThat(service.rotate(null)).isEmpty();
	}

	// ── 로그아웃 ──

	@Test
	void 로그아웃하면_그_family의_토큰은_쓸_수_없고_다른_기기는_유지된다() {
		IssuedRefreshToken pc = service.issue(USERNAME);
		IssuedRefreshToken phone = service.issue(USERNAME);

		service.revoke(pc.value());

		assertThat(service.rotate(pc.value())).isEmpty();
		assertThat(service.rotate(phone.value())).isPresent();
	}

	@Test
	void 로그아웃은_없는_토큰이나_두_번_불러도_조용히_끝난다() {
		IssuedRefreshToken token = service.issue(USERNAME);

		service.revoke(token.value());
		service.revoke(token.value());
		service.revoke("no-such-token");
		service.revoke(null);

		assertThat(stored(token).isRevoked()).isTrue();
	}
}
