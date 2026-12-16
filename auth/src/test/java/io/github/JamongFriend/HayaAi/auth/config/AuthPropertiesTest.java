package io.github.JamongFriend.HayaAi.auth.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.PASSWORD_HASH;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 계정 설정 검증: 잘못된 설정이면 앱 시작 때 멈춰야 한다 (fail-fast) */
class AuthPropertiesTest {

	@Test
	void 아이디와_BCrypt_해시가_있으면_만들어진다() {
		AuthProperties properties = new AuthProperties(USERNAME, PASSWORD_HASH);

		assertThat(properties.username()).isEqualTo(USERNAME);
		assertThat(properties.passwordHash()).isEqualTo(PASSWORD_HASH);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = "   ")
	void 아이디가_비어_있으면_실패한다(String username) {
		assertThatThrownBy(() -> new AuthProperties(username, PASSWORD_HASH))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("AUTH_USERNAME");
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = "password")   // 해시 대신 비밀번호 원문을 넣은 실수
	void 비밀번호_해시가_없거나_BCrypt_형식이_아니면_실패한다(String passwordHash) {
		assertThatThrownBy(() -> new AuthProperties(USERNAME, passwordHash))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("AUTH_PASSWORD_HASH");
	}
}
