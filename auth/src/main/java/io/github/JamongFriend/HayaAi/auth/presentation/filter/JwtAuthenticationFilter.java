package io.github.JamongFriend.HayaAi.auth.presentation.filter;

import io.github.JamongFriend.HayaAi.auth.application.AccessTokenProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * 요청의 "Authorization: Bearer <토큰>" 을 읽어, 유효하면 이 요청을 그 사용자로 인증된 상태로 만든다.
 *
 * 역할 나눔
 * - 이 필터: "누구인가" 만 정한다. 토큰이 없거나 틀려도 막지 않고 그대로 다음 필터로 넘긴다
 * - SecurityConfig 의 authorizeHttpRequests: "들어와도 되는가" 를 정한다
 * - 401 엔트리포인트: 막힌 요청에 응답한다
 * → 로그인처럼 토큰 없이 여는 주소도 같은 필터를 지나가지만 문제없고, 거절 응답은 한 곳에서만 만든다
 *
 * 세션이 없으므로(STATELESS) 요청마다 토큰을 다시 검증한다. 인증 정보는 요청이 끝나면
 * 스프링 시큐리티(SecurityContextHolderFilter)가 비운다.
 *
 * @Component 를 붙이지 않는다: 붙이면 스프링 부트가 일반 서블릿 필터로도 자동 등록해서
 * 보안 필터 체인 안과 밖에서 두 번 실행된다. SecurityConfig 가 직접 만들어 체인에 넣는다.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String BEARER = "Bearer ";

	private final AccessTokenProvider tokenProvider;
	private final SecurityContextHolderStrategy contextHolder = SecurityContextHolder.getContextHolderStrategy();

	public JwtAuthenticationFilter(AccessTokenProvider tokenProvider) {
		this.tokenProvider = tokenProvider;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		bearerToken(request)
				.flatMap(tokenProvider::verifyAccessToken)
				.ifPresent(this::authenticate);

		chain.doFilter(request, response);
	}

	/** "Bearer abc" → "abc". 헤더가 없거나 다른 방식(Basic 등)이면 비어 있다. Bearer 는 대소문자를 가리지 않는다 (RFC 6750) */
	private static Optional<String> bearerToken(HttpServletRequest request) {
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (header == null || !header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
			return Optional.empty();
		}
		String token = header.substring(BEARER.length()).trim();
		return token.isEmpty() ? Optional.empty() : Optional.of(token);
	}

	/**
	 * 인증된 사용자로 표시한다.
	 * - principal: 아이디. 계정이 하나뿐이고 토큰 서명이 이미 "우리가 발급했다" 를 보장하므로 DB·환경변수를 다시 조회하지 않는다
	 * - credentials: null. 비밀번호는 로그인 때만 쓰고 들고 다니지 않는다
	 * - 권한: 없음. 지금은 "로그인했는가" 만 따진다 (역할이 생기면 토큰에 담고 여기서 꺼낸다)
	 */
	private void authenticate(String username) {
		UsernamePasswordAuthenticationToken authentication =
				UsernamePasswordAuthenticationToken.authenticated(username, null, List.of());
		SecurityContext context = contextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		contextHolder.setContext(context);
	}
}
