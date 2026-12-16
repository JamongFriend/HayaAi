package io.github.JamongFriend.HayaAi.auth.infrastructure;

import io.github.JamongFriend.HayaAi.auth.config.AuthProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.PASSWORD_HASH;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 사용자 조회: 스프링 없이 생성자로 만들어 테스트한다 */
class EnvUserDetailsServiceTest {

	private final EnvUserDetailsService service = new EnvUserDetailsService(new AuthProperties(USERNAME, PASSWORD_HASH));

	@Test
	void 설정된_아이디면_해시와_USER_권한을_가진_사용자를_돌려준다() {
		UserDetails user = service.loadUserByUsername(USERNAME);

		assertThat(user.getUsername()).isEqualTo(USERNAME);
		assertThat(user.getPassword()).isEqualTo(PASSWORD_HASH);   // 비교는 Provider 가 하므로 해시를 그대로 넘긴다
		assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");
	}

	@Test
	void 다른_아이디면_UsernameNotFoundException() {
		assertThatThrownBy(() -> service.loadUserByUsername("nobody"))
				.isInstanceOf(UsernameNotFoundException.class);
	}

	@Test
	void 아이디가_null이어도_NPE_없이_UsernameNotFoundException() {
		assertThatThrownBy(() -> service.loadUserByUsername(null))
				.isInstanceOf(UsernameNotFoundException.class);
	}

	@Test
	void 부를_때마다_새_객체를_돌려준다() {
		// 인증 후 스프링이 UserDetails 의 비밀번호를 지우므로(eraseCredentials) 같은 객체를 돌려쓰면 안 된다
		assertThat(service.loadUserByUsername(USERNAME)).isNotSameAs(service.loadUserByUsername(USERNAME));
	}
}
