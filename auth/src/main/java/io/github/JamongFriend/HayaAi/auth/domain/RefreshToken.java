package io.github.JamongFriend.HayaAi.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;

/**
 * 발급한 리프레시 토큰 한 개. 토큰 원문은 저장하지 않고 해시만 저장한다.
 * → DB 가 유출돼도 그 값으로는 토큰을 새로 받을 수 없다 (비밀번호를 해시로 저장하는 것과 같은 이유)
 *
 * family(로그인 묶음)
 * - 로그인할 때 새 family 가 생기고, rotation 으로 이어지는 토큰들은 같은 familyId 를 갖는다
 * - 기기마다 로그인하므로 family = 기기 하나의 로그인 상태. PC 를 로그아웃해도 안드로이드 family 는 그대로
 * - 이미 사용한(usedAt) 토큰이 다시 오면 도난 신호 → 서비스가 그 family 전체를 폐기한다
 *
 * 상태
 * - 사용 가능: 사용 안 함 + 폐기 안 됨 + 만료 전
 * - usedAt: rotation 으로 새 토큰과 바꿔 준 시각 (한 번만 쓸 수 있다)
 * - revokedAt: 로그아웃·도난 감지로 폐기한 시각
 * 행은 바로 지우지 않는다: 사용한 토큰이 남아 있어야 "다시 온 것" 을 알아챌 수 있다
 */
@Entity
@Table(name = "refresh_token", indexes = @Index(name = "idx_refresh_token_family", columnList = "familyId"))
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** 토큰 원문의 SHA-256 (16진수 64자). 요청으로 온 토큰을 같은 방식으로 해시해서 찾는다 */
	@Column(nullable = false, unique = true, length = 64)
	private String tokenHash;

	/** 로그인 묶음 (UUID) */
	@Column(nullable = false, length = 36)
	private String familyId;

	@Column(nullable = false, length = 100)
	private String username;

	@Column(nullable = false)
	private Instant issuedAt;

	@Column(nullable = false)
	private Instant expiresAt;

	private Instant usedAt;

	private Instant revokedAt;

	protected RefreshToken() {
	}

	private RefreshToken(String tokenHash, String familyId, String username, Instant issuedAt, Instant expiresAt) {
		this.tokenHash = tokenHash;
		this.familyId = familyId;
		this.username = username;
		this.issuedAt = issuedAt;
		this.expiresAt = expiresAt;
	}

	public static RefreshToken issue(String tokenHash, String familyId, String username, Instant now, Duration ttl) {
		if (tokenHash == null || tokenHash.isBlank() || familyId == null || familyId.isBlank()
				|| username == null || username.isBlank()) {
			throw new IllegalArgumentException("토큰 해시, family, 아이디는 비어 있을 수 없습니다");
		}
		if (ttl == null || ttl.isNegative() || ttl.isZero()) {
			throw new IllegalArgumentException("리프레시 토큰 유효 시간은 0보다 커야 합니다");
		}
		return new RefreshToken(tokenHash, familyId, username, now, now.plus(ttl));
	}

	public boolean isExpired(Instant now) {
		return !now.isBefore(expiresAt);   // 만료 시각 그 순간부터 만료
	}

	public boolean isUsed() {
		return usedAt != null;
	}

	public boolean isRevoked() {
		return revokedAt != null;
	}

	public boolean isUsable(Instant now) {
		return !isUsed() && !isRevoked() && !isExpired(now);
	}

	/** rotation: 새 토큰과 바꿔 주면서 이 토큰은 다시 못 쓰게 한다. 쓸 수 없는 토큰이면 서비스의 실수라서 예외 */
	public void markUsed(Instant now) {
		if (!isUsable(now)) {
			throw new IllegalStateException("사용할 수 없는 리프레시 토큰입니다");
		}
		this.usedAt = now;
	}

	/** 폐기. 이미 폐기됐으면 처음 시각을 유지한다 */
	public void revoke(Instant now) {
		if (revokedAt == null) {
			this.revokedAt = now;
		}
	}

	public Long getId() { return id; }
	public String getTokenHash() { return tokenHash; }
	public String getFamilyId() { return familyId; }
	public String getUsername() { return username; }
	public Instant getIssuedAt() { return issuedAt; }
	public Instant getExpiresAt() { return expiresAt; }
	public Instant getUsedAt() { return usedAt; }
	public Instant getRevokedAt() { return revokedAt; }
}
