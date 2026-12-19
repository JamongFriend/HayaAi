package io.github.JamongFriend.HayaAi.auth.application;

/**
 * 리프레시 토큰으로 갱신할 수 없다 → 클라이언트는 다시 로그인해야 한다.
 * 없는 토큰, 만료, 폐기, 재사용을 구분하지 않는다 (이유를 알려 주면 공격자에게 힌트가 된다. 재사용은 서버 로그에 남는다).
 *
 * AuthenticationException 을 상속하지 않는 이유: 로그인 실패와 응답 문구가 달라서 예외 처리기가 따로 다룬다.
 */
public class InvalidRefreshTokenException extends RuntimeException {

	public InvalidRefreshTokenException() {
		super("사용할 수 없는 리프레시 토큰입니다");
	}
}
