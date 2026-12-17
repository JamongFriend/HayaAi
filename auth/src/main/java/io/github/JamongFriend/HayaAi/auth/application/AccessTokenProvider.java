package io.github.JamongFriend.HayaAi.auth.application;

import java.util.Optional;

/**
 * 액세스 토큰 발급기. AuthService 는 이 인터페이스만 알고, 실제 구현(JWT, jjwt)은 infrastructure/JwtProvider 에 있다.
 * → application 이 infrastructure 를 import 하지 않는다 (캘린더의 SpecialDaySource 와 같은 구조)
 */
public interface AccessTokenProvider {

	AccessToken createAccessToken(String username);

	/**
	 * 토큰이 우리가 발급한 유효한 토큰이면 주인 아이디를 돌려준다.
	 * 서명이 틀리거나, 만료됐거나, 발급자가 다르거나, 형식이 깨졌으면 비어 있다 (예외를 던지지 않는다).
	 */
	Optional<String> verifyAccessToken(String token);
}
