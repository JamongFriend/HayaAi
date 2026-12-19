package io.github.JamongFriend.HayaAi.auth.application;

/**
 * 로그인·갱신 성공 결과: 아이디 + 액세스 토큰 + 리프레시 토큰. 갱신해도 두 토큰이 모두 새로 나오므로 모양이 같다.
 *
 * 컨트롤러의 응답 DTO 와 따로 두는 이유: application 이 presentation(DTO)을 몰라야 한다 (레이어 규칙).
 */
public record LoginResult(String username, AccessToken accessToken, IssuedRefreshToken refreshToken) {
}
