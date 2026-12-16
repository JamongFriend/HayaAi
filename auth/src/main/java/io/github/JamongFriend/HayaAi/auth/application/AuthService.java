package io.github.JamongFriend.HayaAi.auth.application;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * 로그인 기능. 아이디·비밀번호가 맞는지는 직접 판단하지 않고 AuthenticationManager 에 맡기고,
 * 맞으면 액세스 토큰을 발급한다.
 *
 * 틀리면 AuthenticationManager 가 던진 AuthenticationException(BadCredentialsException)이 그대로 올라가고,
 * 컨트롤러 쪽 예외 처리기가 401 로 바꾼다. 여기서 잡아서 null·false 로 바꾸지 않는다.
 */
@Service
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final AccessTokenProvider accessTokenProvider;

	public AuthService(AuthenticationManager authenticationManager, AccessTokenProvider accessTokenProvider) {
		this.authenticationManager = authenticationManager;
		this.accessTokenProvider = accessTokenProvider;
	}

	public LoginResult login(String username, String password) {
		// 아직 검증 전인 "아이디·비밀번호 묶음"을 만들어 검사기에 넘긴다
		Authentication request = UsernamePasswordAuthenticationToken.unauthenticated(username, password);
		// 맞으면 인증된 Authentication 이 돌아오고, 틀리면 여기서 예외가 던져진다 (아래 토큰 발급까지 오지 않음)
		Authentication authenticated = authenticationManager.authenticate(request);

		// 토큰의 주인(sub)은 입력값이 아니라 검증을 통과한 이름으로
		AccessToken accessToken = accessTokenProvider.createAccessToken(authenticated.getName());
		return new LoginResult(authenticated.getName(), accessToken);
	}
}
