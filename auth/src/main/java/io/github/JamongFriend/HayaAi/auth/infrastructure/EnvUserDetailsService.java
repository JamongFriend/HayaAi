package io.github.JamongFriend.HayaAi.auth.infrastructure;

import io.github.JamongFriend.HayaAi.auth.config.AuthProperties;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 로그인할 사용자를 찾아 준다. 계정은 환경변수의 1개뿐 (AuthProperties).
 *
 * 하는 일은 "아이디 → 사용자 정보(저장된 비밀번호 해시 포함)"까지. 비밀번호 비교는 하지 않는다
 * → DaoAuthenticationProvider 가 PasswordEncoder 로 비교한다.
 * 사용자가 여럿이 되면 이 클래스만 DB 조회로 바꾸면 되고, 로그인 흐름은 그대로다.
 */
@Service
public class EnvUserDetailsService implements UserDetailsService {

	private final AuthProperties authProperties;

	public EnvUserDetailsService(AuthProperties authProperties) {
		this.authProperties = authProperties;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		if (!authProperties.username().equals(username)) {
			throw new UsernameNotFoundException("사용자를 찾을 수 없습니다");
		}
		// 매번 새로 만든다: 인증이 끝나면 스프링이 UserDetails 의 비밀번호를 지우므로(eraseCredentials),
		// 하나를 만들어 두고 돌려쓰면 두 번째 로그인부터 실패한다
		return User.withUsername(authProperties.username())
				.password(authProperties.passwordHash())
				.roles("USER")
				.build();
	}
}
