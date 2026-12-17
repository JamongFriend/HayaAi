package io.github.JamongFriend.HayaAi.auth.infrastructure;

import io.github.JamongFriend.HayaAi.auth.domain.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

/** 리프레시 토큰. 요청으로 온 토큰은 해시로 찾는다 (원문은 저장하지 않으므로) */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByTokenHash(String tokenHash);

	/**
	 * rotation 용 조회: 찾은 행에 쓰기 잠금을 건다 (SELECT ... FOR UPDATE). 트랜잭션 안에서만 쓴다.
	 * 같은 토큰으로 요청 두 개가 동시에 오면, 두 번째 요청은 첫 번째 트랜잭션이 끝날 때까지 기다렸다가
	 * "이미 사용됨" 상태를 읽는다 → 한 토큰으로 새 토큰을 두 번 받을 수 없다
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from RefreshToken t where t.tokenHash = :tokenHash")
	Optional<RefreshToken> findForUpdateByTokenHash(@Param("tokenHash") String tokenHash);

	/**
	 * 한 로그인 묶음(family)의 아직 폐기 안 된 토큰을 모두 폐기한다 (로그아웃, 도난 감지).
	 * 행을 하나씩 불러와 바꾸지 않고 UPDATE 한 번으로 처리한다.
	 * clearAutomatically: 영속성 컨텍스트에 남은 옛 상태(폐기 전)를 비워서, 이후 조회가 DB 의 새 값을 읽게 한다
	 *
	 * @return 폐기한 토큰 수
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("update RefreshToken t set t.revokedAt = :now where t.familyId = :familyId and t.revokedAt is null")
	int revokeFamily(@Param("familyId") String familyId, @Param("now") Instant now);
}
