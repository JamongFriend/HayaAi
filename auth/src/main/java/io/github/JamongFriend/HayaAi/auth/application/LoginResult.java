package io.github.JamongFriend.HayaAi.auth.application;

/**
 * 로그인 성공 결과: 로그인한 아이디 + 발급한 액세스 토큰. 5단계에서 리프레시 토큰이 추가된다.
 *
 * 컨트롤러의 응답 DTO 와 따로 두는 이유: application 이 presentation(DTO)을 몰라야 한다 (레이어 규칙).
 */
public record LoginResult(String username, AccessToken accessToken) {
}
