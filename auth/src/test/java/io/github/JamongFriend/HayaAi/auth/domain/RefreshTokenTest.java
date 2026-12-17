package io.github.JamongFriend.HayaAi.auth.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 리프레시 토큰의 상태 규칙 (DB 없이) */
class RefreshTokenTest {

	private static final Instant NOW = Instant.parse("2026-12-17T00:00:00Z");
	private static final Duration TTL = Duration.ofDays(60);

	private RefreshToken issue() {
		return RefreshToken.issue("a".repeat(64), "family-1", USERNAME, NOW, TTL);
	}

	@Test
	void 발급하면_지금부터_유효시간_뒤에_만료되고_바로_쓸_수_있다() {
		RefreshToken token = issue();

		assertThat(token.getIssuedAt()).isEqualTo(NOW);
		assertThat(token.getExpiresAt()).isEqualTo(NOW.plus(TTL));
		assertThat(token.isUsable(NOW)).isTrue();
	}

	@Test
	void 만료_시각_그_순간부터는_쓸_수_없다() {
		RefreshToken token = issue();

		assertThat(token.isUsable(NOW.plus(TTL).minusSeconds(1))).isTrue();
		assertThat(token.isExpired(NOW.plus(TTL))).isTrue();
		assertThat(token.isUsable(NOW.plus(TTL))).isFalse();
	}

	@Test
	void 한_번_사용하면_다시_쓸_수_없다() {
		RefreshToken token = issue();
		Instant later = NOW.plusSeconds(10);

		token.markUsed(later);

		assertThat(token.isUsed()).isTrue();
		assertThat(token.getUsedAt()).isEqualTo(later);
		assertThat(token.isUsable(later)).isFalse();
		assertThatThrownBy(() -> token.markUsed(later)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void 폐기하면_쓸_수_없고_두_번_폐기해도_처음_시각을_유지한다() {
		RefreshToken token = issue();

		token.revoke(NOW.plusSeconds(1));
		token.revoke(NOW.plusSeconds(2));

		assertThat(token.isUsable(NOW.plusSeconds(3))).isFalse();
		assertThat(token.getRevokedAt()).isEqualTo(NOW.plusSeconds(1));
		assertThatThrownBy(() -> token.markUsed(NOW.plusSeconds(3))).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void 만료된_토큰은_사용_처리할_수_없다() {
		RefreshToken token = issue();

		assertThatThrownBy(() -> token.markUsed(NOW.plus(TTL))).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void 필수_값이_비었거나_유효시간이_0_이하면_만들_수_없다() {
		assertThatThrownBy(() -> RefreshToken.issue(" ", "f", USERNAME, NOW, TTL)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> RefreshToken.issue("h", null, USERNAME, NOW, TTL)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> RefreshToken.issue("h", "f", "", NOW, TTL)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> RefreshToken.issue("h", "f", USERNAME, NOW, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
	}
}
