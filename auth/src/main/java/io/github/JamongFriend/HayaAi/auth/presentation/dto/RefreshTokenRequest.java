package io.github.JamongFriend.HayaAi.auth.presentation.dto;

/**
 * 갱신·로그아웃 요청 JSON: {"refreshToken": "..."}
 * 값이 없거나 비어 있어도 여기서 막지 않는다: 갱신은 401, 로그아웃은 204 로 서비스가 처리한다.
 */
public record RefreshTokenRequest(String refreshToken) {
}
