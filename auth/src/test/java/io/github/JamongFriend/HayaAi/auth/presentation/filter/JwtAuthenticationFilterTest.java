package io.github.JamongFriend.HayaAi.auth.presentation.filter;

import io.github.JamongFriend.HayaAi.auth.application.AccessToken;
import io.github.JamongFriend.HayaAi.auth.application.AccessTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * JWT 필터 단위 테스트. 토큰 검증기는 가짜로 바꿔서 "헤더를 어떻게 읽고 무엇을 인증 상태로 남기는지" 만 본다.
 * 진짜 토큰과 보안 체인을 함께 쓰는 확인은 AuthApiTest 에서 한다.
 */
class JwtAuthenticationFilterTest {

	private static final String VALID = "valid-token";

	/** VALID 만 통과시키고, 무엇을 검증하려 했는지 기록하는 가짜 */
	private static class FakeTokenProvider implements AccessTokenProvider {
		final List<String> verified = new ArrayList<>();

		@Override
		public AccessToken createAccessToken(String username) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Optional<String> verifyAccessToken(String token) {
			verified.add(token);
			return VALID.equals(token) ? Optional.of(USERNAME) : Optional.empty();
		}
	}

	private final FakeTokenProvider tokenProvider = new FakeTokenProvider();
	private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(tokenProvider);

	/** 다음 필터가 불렸는지, 불릴 때 인증 상태가 무엇이었는지 */
	private boolean chainCalled;
	private Authentication seenByNext;

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
	}

	private void run(String authorizationHeader) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/entries");
		if (authorizationHeader != null) {
			request.addHeader("Authorization", authorizationHeader);
		}
		filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
			chainCalled = true;
			seenByNext = SecurityContextHolder.getContext().getAuthentication();
		});
	}

	@Test
	void 유효한_Bearer_토큰이면_그_아이디로_인증된_채_다음으로_넘긴다() throws Exception {
		run("Bearer " + VALID);

		assertThat(chainCalled).isTrue();
		assertThat(seenByNext).isNotNull();
		assertThat(seenByNext.isAuthenticated()).isTrue();
		assertThat(seenByNext.getName()).isEqualTo(USERNAME);
		assertThat(seenByNext.getCredentials()).isNull();
		assertThat(tokenProvider.verified).containsExactly(VALID);
	}

	@Test
	void Bearer는_대소문자를_가리지_않는다() throws Exception {
		run("bearer " + VALID);

		assertThat(seenByNext).isNotNull();
	}

	@Test
	void 헤더가_없으면_인증하지_않고_막지도_않는다() throws Exception {
		run(null);

		assertThat(chainCalled).isTrue();
		assertThat(seenByNext).isNull();
		assertThat(tokenProvider.verified).isEmpty();
	}

	@Test
	void 틀린_토큰이면_인증하지_않고_막지도_않는다() throws Exception {
		run("Bearer wrong-token");

		assertThat(chainCalled).isTrue();   // 거절은 뒤의 인가 규칙과 401 엔트리포인트가 한다
		assertThat(seenByNext).isNull();
	}

	@Test
	void Bearer가_아닌_방식은_검증하지_않는다() throws Exception {
		run("Basic dGVzdGVyOnRlc3Q=");

		assertThat(seenByNext).isNull();
		assertThat(tokenProvider.verified).isEmpty();
	}

	@Test
	void Bearer_뒤가_비었으면_검증하지_않는다() throws Exception {
		run("Bearer   ");

		assertThat(seenByNext).isNull();
		assertThat(tokenProvider.verified).isEmpty();
	}

	@Test
	void 접두사가_없는_토큰만_있으면_검증하지_않는다() throws Exception {
		run(VALID);

		assertThat(seenByNext).isNull();
		assertThat(tokenProvider.verified).isEmpty();
	}
}
