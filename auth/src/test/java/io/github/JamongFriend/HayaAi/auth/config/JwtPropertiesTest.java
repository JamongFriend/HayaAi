package io.github.JamongFriend.HayaAi.auth.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.time.Duration;
import java.util.Base64;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.ISSUER;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.JWT_SECRET;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** JWT 설정 검증: 서명 키가 없거나 약하면 앱 시작 때 멈춰야 한다 */
class JwtPropertiesTest {

	private static final Duration TTL = Duration.ofMinutes(30);

	@Test
	void 올바른_설정이면_만들어지고_키_바이트를_돌려준다() {
		JwtProperties properties = new JwtProperties(JWT_SECRET, ISSUER, TTL);

		assertThat(properties.secretBytes()).hasSize(32);
		assertThat(properties.accessTokenTtl()).isEqualTo(TTL);
	}

	@ParameterizedTest
	@NullAndEmptySource
	void 서명_키가_없으면_실패한다(String secret) {
		assertThatThrownBy(() -> new JwtProperties(secret, ISSUER, TTL))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("JWT_SECRET");
	}

	@Test
	void 서명_키가_32바이트보다_짧으면_실패한다() {
		String shortSecret = Base64.getEncoder().encodeToString(new byte[31]);

		assertThatThrownBy(() -> new JwtProperties(shortSecret, ISSUER, TTL))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("32바이트");
	}

	@Test
	void 서명_키가_Base64가_아니면_실패한다() {
		assertThatThrownBy(() -> new JwtProperties("이건-base64-가-아님!", ISSUER, TTL))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Base64");
	}

	@ParameterizedTest
	@NullAndEmptySource
	void 발급자가_없으면_실패한다(String issuer) {
		assertThatThrownBy(() -> new JwtProperties(JWT_SECRET, issuer, TTL))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void 유효_시간이_없거나_0_이하이면_실패한다() {
		assertThatThrownBy(() -> new JwtProperties(JWT_SECRET, ISSUER, null))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new JwtProperties(JWT_SECRET, ISSUER, Duration.ZERO))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new JwtProperties(JWT_SECRET, ISSUER, Duration.ofMinutes(-1)))
				.isInstanceOf(IllegalStateException.class);
	}
}
