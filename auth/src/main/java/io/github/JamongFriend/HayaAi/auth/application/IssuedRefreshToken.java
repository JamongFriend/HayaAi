package io.github.JamongFriend.HayaAi.auth.application;

import java.time.Instant;

/**
 * 클라이언트에게 줄 리프레시 토큰 원문과 만료 시각.
 * 원문은 발급하는 이 순간에만 존재한다 (DB 에는 해시만 저장) → 잃어버리면 다시 로그인해야 한다.
 */
public record IssuedRefreshToken(String value, Instant expiresAt) {
}
