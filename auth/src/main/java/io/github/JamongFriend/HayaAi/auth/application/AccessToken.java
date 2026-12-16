package io.github.JamongFriend.HayaAi.auth.application;

import java.time.Instant;

/**
 * 발급한 액세스 토큰과 만료 시각.
 * 만료 시각을 같이 주면 클라이언트가 토큰을 열어 보지 않고도 "언제 갱신할지" 알 수 있다.
 */
public record AccessToken(String value, Instant expiresAt) {
}
