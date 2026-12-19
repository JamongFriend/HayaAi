package io.github.JamongFriend.HayaAi.auth.application;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * 로그인 · 갱신 · 로그아웃. 아이디·비밀번호가 맞는지는 AuthenticationManager 에, 리프레시 토큰의 상태는
 * RefreshTokenService 에 맡기고, 여기서는 통과했을 때 토큰을 묶어 돌려준다.
 *
 * 이 클래스에는 @Transactional 을 붙이지 않는다: 트랜잭션은 RefreshTokenService 의 메서드마다 끝난다.
 * refresh 를 트랜잭션으로 감싸면 InvalidRefreshTokenException 때 롤백되어, 재사용 감지로 한 family 폐기까지 취소된다.
 */
@Service
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final AccessTokenProvider accessTokenProvider;
	private final RefreshTokenService refreshTokenService;
	private final LoginAttemptLimiter loginAttemptLimiter;

	public AuthService(AuthenticationManager authenticationManager, AccessTokenProvider accessTokenProvider,
					   RefreshTokenService refreshTokenService, LoginAttemptLimiter loginAttemptLimiter) {
		this.authenticationManager = authenticationManager;
		this.accessTokenProvider = accessTokenProvider;
		this.refreshTokenService = refreshTokenService;
		this.loginAttemptLimiter = loginAttemptLimiter;
	}

	/**
	 * 틀리면 AuthenticationManager 가 던진 AuthenticationException(BadCredentialsException)이 그대로 올라가고,
	 * 컨트롤러 쪽 예외 처리기가 401 로 바꾼다. 여기서 잡아서 null·false 로 바꾸지 않는다.
	 *
	 * @param clientAddress 요청한 쪽의 IP. 시도 횟수를 이 주소별로 센다
	 * @throws TooManyLoginAttemptsException 시도 횟수를 다 썼을 때. 비밀번호가 맞아도 검사하지 않는다
	 */
	public LoginResult login(String username, String password, String clientAddress) {
		loginAttemptLimiter.acquire(clientAddress);

		// 아직 검증 전인 "아이디·비밀번호 묶음"을 만들어 검사기에 넘긴다
		Authentication request = UsernamePasswordAuthenticationToken.unauthenticated(username, password);
		// 맞으면 인증된 Authentication 이 돌아오고, 틀리면 여기서 예외가 던져진다 (아래 토큰 발급까지 오지 않음)
		Authentication authenticated = authenticationManager.authenticate(request);
		loginAttemptLimiter.reset(clientAddress);

		// 토큰의 주인(sub)은 입력값이 아니라 검증을 통과한 이름으로
		String name = authenticated.getName();
		return new LoginResult(name, accessTokenProvider.createAccessToken(name), refreshTokenService.issue(name));
	}

	/**
	 * 리프레시 토큰을 새 액세스 토큰 + 새 리프레시 토큰으로 바꾼다 (쓴 토큰은 다시 쓸 수 없다).
	 *
	 * @throws InvalidRefreshTokenException 없는 토큰, 만료, 폐기, 재사용. rotate 의 트랜잭션이 커밋된 뒤에 던진다
	 */
	public LoginResult refresh(String refreshToken) {
		RotatedRefreshToken rotated = refreshTokenService.rotate(refreshToken)
				.orElseThrow(InvalidRefreshTokenException::new);
		return new LoginResult(
				rotated.username(),
				accessTokenProvider.createAccessToken(rotated.username()),
				rotated.refreshToken());
	}

	/**
	 * 이 기기의 로그인을 끝낸다. 모르는 토큰이어도 조용히 성공한다.
	 * 이미 나간 액세스 토큰은 DB 를 보지 않으므로 만료(30분)까지 유효하다 → 클라이언트가 함께 지워야 한다
	 */
	public void logout(String refreshToken) {
		refreshTokenService.revoke(refreshToken);
	}
}
