package io.github.JamongFriend.HayaAi.auth.application;

/**
 * 액세스 토큰 발급기. AuthService 는 이 인터페이스만 알고, 실제 구현(JWT, jjwt)은 infrastructure/JwtProvider 에 있다.
 * → application 이 infrastructure 를 import 하지 않는다 (캘린더의 SpecialDaySource 와 같은 구조)
 */
public interface AccessTokenProvider {

	AccessToken createAccessToken(String username);
}
