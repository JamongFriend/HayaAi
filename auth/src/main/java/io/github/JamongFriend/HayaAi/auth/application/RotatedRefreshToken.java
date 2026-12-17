package io.github.JamongFriend.HayaAi.auth.application;

/**
 * rotation 성공 결과: 토큰 주인(새 액세스 토큰을 만들 때 쓴다) + 새 리프레시 토큰.
 */
public record RotatedRefreshToken(String username, IssuedRefreshToken refreshToken) {
}
