package io.github.JamongFriend.HayaAi.auth.application;

import io.github.JamongFriend.HayaAi.auth.config.AuthProperties;
import io.github.JamongFriend.HayaAi.auth.config.LoginAttemptProperties;
import io.github.JamongFriend.HayaAi.auth.config.SecurityConfig;
import io.github.JamongFriend.HayaAi.auth.infrastructure.EnvUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.PASSWORD;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.PASSWORD_HASH;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 로그인 서비스. 검사기(AuthenticationManager)는 SecurityConfig 와 똑같이 조립한 진짜를 쓰고,
 * 토큰 발급기만 가짜로 바꾼다 → 서명 키 없이 "인증 성공일 때만 토큰을 발급하는지" 확인
 * (AccessTokenProvider 를 인터페이스로 둔 덕분에 가능)
 */
class AuthServiceTest {

	/** 누구에게 발급했는지 기록하는 가짜 발급기 */
	private static class RecordingTokenProvider implements AccessTokenProvider {
		final List<String> issuedTo = new ArrayList<>();

		@Override
		public AccessToken createAccessToken(String username) {
			issuedTo.add(username);
			return new AccessToken("token-for-" + username, Instant.parse("2026-12-16T00:30:00Z"));
		}

		@Override
		public Optional<String> verifyAccessToken(String token) {
			return Optional.empty();   // 로그인 서비스는 검증을 쓰지 않는다
		}
	}

	private static final String ADDRESS = "203.0.113.1";
	private static final IssuedRefreshToken REFRESH =
			new IssuedRefreshToken("refresh", Instant.parse("2027-02-14T00:00:00Z"));

	private final RecordingTokenProvider tokenProvider = new RecordingTokenProvider();
	private final AuthenticationManager authenticationManager = new SecurityConfig().authenticationManager(
			new EnvUserDetailsService(new AuthProperties(USERNAME, PASSWORD_HASH)),
			new BCryptPasswordEncoder());
	private final RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
	private final AuthService service = new AuthService(authenticationManager, tokenProvider, refreshTokenService,
			new LoginAttemptLimiter(new LoginAttemptProperties(2, Duration.ofMinutes(15))));

	@Test
	void 맞는_아이디와_비밀번호면_아이디와_토큰을_돌려준다() {
		when(refreshTokenService.issue(USERNAME)).thenReturn(REFRESH);

		LoginResult result = service.login(USERNAME, PASSWORD, ADDRESS);

		assertThat(result.username()).isEqualTo(USERNAME);
		assertThat(result.accessToken().value()).isEqualTo("token-for-" + USERNAME);
		assertThat(result.refreshToken()).isEqualTo(REFRESH);
		assertThat(tokenProvider.issuedTo).containsExactly(USERNAME);
	}

	@Test
	void 두_번째_로그인도_성공한다() {
		// 사용자 객체를 돌려쓰면 첫 로그인 후 지워진 비밀번호 때문에 두 번째가 실패한다 (EnvUserDetailsService 주석)
		service.login(USERNAME, PASSWORD, ADDRESS);

		assertThat(service.login(USERNAME, PASSWORD, ADDRESS).username()).isEqualTo(USERNAME);
	}

	@Test
	void 비밀번호가_틀리면_BadCredentialsException_이고_토큰을_발급하지_않는다() {
		assertThatThrownBy(() -> service.login(USERNAME, "wrong", ADDRESS))
				.isInstanceOf(BadCredentialsException.class);
		assertThat(tokenProvider.issuedTo).isEmpty();
		verifyNoInteractions(refreshTokenService);
	}

	@Test
	void 없는_아이디도_같은_BadCredentialsException_이다() {
		// UsernameNotFoundException 이 그대로 나오면 "이 아이디는 없다"가 드러난다 → Provider 가 바꿔 준다
		assertThatThrownBy(() -> service.login("nobody", PASSWORD, ADDRESS))
				.isExactlyInstanceOf(BadCredentialsException.class);
		assertThat(tokenProvider.issuedTo).isEmpty();
		verifyNoInteractions(refreshTokenService);
	}

	@Test
	void 갱신하면_토큰_주인에게_새_액세스_토큰과_새_리프레시_토큰을_준다() {
		when(refreshTokenService.rotate("old")).thenReturn(Optional.of(new RotatedRefreshToken(USERNAME, REFRESH)));

		LoginResult result = service.refresh("old");

		assertThat(result.username()).isEqualTo(USERNAME);
		assertThat(result.accessToken().value()).isEqualTo("token-for-" + USERNAME);
		assertThat(result.refreshToken()).isEqualTo(REFRESH);
	}

	@Test
	void 갱신에_실패하면_예외이고_액세스_토큰을_발급하지_않는다() {
		when(refreshTokenService.rotate("bad")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.refresh("bad")).isInstanceOf(InvalidRefreshTokenException.class);
		assertThat(tokenProvider.issuedTo).isEmpty();
	}

	@Test
	void 로그아웃하면_리프레시_토큰을_폐기한다() {
		service.logout("token");

		verify(refreshTokenService).revoke("token");
	}

	/** 제한은 2번으로 조립했다 */
	@Test
	void 시도_횟수를_다_쓰면_비밀번호가_맞아도_막는다() {
		for (int i = 0; i < 2; i++) {
			assertThatThrownBy(() -> service.login(USERNAME, "wrong", ADDRESS)).isInstanceOf(BadCredentialsException.class);
		}

		assertThatThrownBy(() -> service.login(USERNAME, PASSWORD, ADDRESS))
				.isInstanceOf(TooManyLoginAttemptsException.class);
		assertThat(tokenProvider.issuedTo).isEmpty();
	}

	@Test
	void 로그인에_성공하면_횟수를_다시_0부터_센다() {
		for (int i = 0; i < 3; i++) {   // 초기화가 없으면 두 번째 바퀴에서 막힌다
			assertThatThrownBy(() -> service.login(USERNAME, "wrong", ADDRESS)).isInstanceOf(BadCredentialsException.class);
			assertThat(service.login(USERNAME, PASSWORD, ADDRESS).username()).isEqualTo(USERNAME);
		}
	}
}
