package io.github.JamongFriend.HayaAi.auth.presentation.dto;

import io.github.JamongFriend.HayaAi.auth.application.LoginResult;

import java.time.Instant;

/**
 * 로그인·갱신 성공 응답 (JSON).
 * 예: { "userId": "haya", "accessToken": "eyJ...", "tokenType": "Bearer", "expiresAt": "2026-12-16T06:00:00Z",
 *       "refreshToken": "q3Zk...", "refreshTokenExpiresAt": "2027-02-14T05:30:00Z" }
 *
 * - tokenType: 클라이언트가 다음 요청에 "Authorization: Bearer {accessToken}" 으로 붙이라는 뜻 (OAuth 2.0 관례)
 * - expiresAt: 액세스 토큰 만료 시각(UTC). 클라이언트는 토큰을 열어 보지 않고도 갱신 시점을 안다
 * - refreshToken: 갱신할 때마다 새 값으로 바뀐다. 클라이언트는 받은 즉시 저장한 값을 덮어써야 한다
 *   (옛 토큰을 다시 보내면 도난으로 보고 이 기기의 로그인을 폐기한다)
 *
 * 서비스 결과(LoginResult)를 그대로 내보내지 않고 응답 모양을 따로 정한다 → 내부 결과가 바뀌어도 API 계약은 지킬 수 있다.
 */
public record LoginResponse(String userId, String accessToken, String tokenType, Instant expiresAt,
							String refreshToken, Instant refreshTokenExpiresAt) {

	private static final String BEARER = "Bearer";

	public static LoginResponse from(LoginResult result) {
		return new LoginResponse(
				result.username(),
				result.accessToken().value(),
				BEARER,
				result.accessToken().expiresAt(),
				result.refreshToken().value(),
				result.refreshToken().expiresAt());
	}
}
