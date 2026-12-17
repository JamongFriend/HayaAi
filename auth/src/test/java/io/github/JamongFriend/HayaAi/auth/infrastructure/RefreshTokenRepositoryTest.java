package io.github.JamongFriend.HayaAi.auth.infrastructure;

import io.github.JamongFriend.HayaAi.auth.domain.RefreshToken;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Duration;
import java.time.Instant;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 리프레시 토큰 저장소: 테스트용 메모리 DB(H2)에서 실제 SQL 로 확인 */
@DataJpaTest
class RefreshTokenRepositoryTest {

	private static final Instant NOW = Instant.parse("2026-12-17T00:00:00Z");
	private static final Duration TTL = Duration.ofDays(60);

	@Autowired
	private RefreshTokenRepository repository;

	private RefreshToken save(String hash, String familyId) {
		return repository.saveAndFlush(RefreshToken.issue(hash, familyId, USERNAME, NOW, TTL));
	}

	private static String hash(char c) {
		return String.valueOf(c).repeat(64);
	}

	@Test
	void 해시로_찾는다() {
		save(hash('a'), "family-1");

		assertThat(repository.findByTokenHash(hash('a')))
				.hasValueSatisfying(token -> {
					assertThat(token.getFamilyId()).isEqualTo("family-1");
					assertThat(token.getUsername()).isEqualTo(USERNAME);
					assertThat(token.getExpiresAt()).isEqualTo(NOW.plus(TTL));
				});
		assertThat(repository.findByTokenHash(hash('z'))).isEmpty();
	}

	@Test
	void 같은_해시는_두_번_저장할_수_없다() {
		save(hash('a'), "family-1");

		assertThatThrownBy(() -> save(hash('a'), "family-2"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void family를_폐기하면_그_family의_토큰만_폐기된다() {
		save(hash('a'), "family-1");
		save(hash('b'), "family-1");
		save(hash('c'), "family-2");
		Instant revokedAt = NOW.plusSeconds(5);

		int revoked = repository.revokeFamily("family-1", revokedAt);

		assertThat(revoked).isEqualTo(2);
		assertThat(repository.findByTokenHash(hash('a')).orElseThrow().getRevokedAt()).isEqualTo(revokedAt);
		assertThat(repository.findByTokenHash(hash('b')).orElseThrow().isRevoked()).isTrue();
		assertThat(repository.findByTokenHash(hash('c')).orElseThrow().isRevoked()).isFalse();
	}

	@Test
	void 이미_폐기된_토큰은_다시_폐기하지_않아_처음_시각이_남는다() {
		RefreshToken token = save(hash('a'), "family-1");
		token.revoke(NOW.plusSeconds(1));
		repository.saveAndFlush(token);

		int revoked = repository.revokeFamily("family-1", NOW.plusSeconds(9));

		assertThat(revoked).isZero();
		assertThat(repository.findByTokenHash(hash('a')).orElseThrow().getRevokedAt()).isEqualTo(NOW.plusSeconds(1));
	}
}
