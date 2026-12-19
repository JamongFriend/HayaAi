package io.github.JamongFriend.HayaAi.auth.application;

import io.github.JamongFriend.HayaAi.auth.config.LoginAttemptProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 비밀번호 대입 공격을 막는다: 접속 주소(IP)마다 정해진 기간에 정해진 횟수만 로그인을 시도할 수 있다.
 *
 * 아이디가 아니라 IP 로 세는 이유: 아이디로 잠그면 공격자가 일부러 틀려서 주인의 로그인을 막을 수 있다.
 * 메모리에 두는 이유: 서버가 1대이고 잃어버려도 되는 짧은 기록이다. 재시작하면 0부터 센다.
 * (서버를 여러 대로 늘리면 Redis 같은 공용 저장소로 옮겨야 한다)
 */
@Component
public class LoginAttemptLimiter {

	private static final Logger log = LoggerFactory.getLogger(LoginAttemptLimiter.class);
	/** 기록이 이만큼 쌓이면 끝난 것을 치운다 → 여러 주소에서 시도해도 메모리가 계속 늘지 않는다 */
	private static final int CLEANUP_SIZE = 1_000;

	private record Attempts(int count, Instant windowEnd) {

		boolean isOver(Instant now) {
			return !now.isBefore(windowEnd);
		}
	}

	private final ConcurrentMap<String, Attempts> attemptsByAddress = new ConcurrentHashMap<>();
	private final int maxAttempts;
	private final Duration window;
	private final Clock clock;

	@Autowired
	public LoginAttemptLimiter(LoginAttemptProperties properties) {
		this(properties, Clock.systemUTC());
	}

	/** 테스트에서 시각을 정하려고 Clock 을 받는다 */
	LoginAttemptLimiter(LoginAttemptProperties properties, Clock clock) {
		this.maxAttempts = properties.maxAttempts();
		this.window = properties.window();
		this.clock = clock;
	}

	/**
	 * 시도 1번을 쓴다. 비밀번호를 검사하기 "전에" 부른다.
	 * 틀린 뒤에 세면, 동시에 보낸 요청 수백 개가 모두 "아직 0번" 을 보고 통과할 수 있다.
	 * compute 는 같은 주소에 대해 한 번에 하나씩 실행되므로 횟수가 새지 않는다.
	 *
	 * @throws TooManyLoginAttemptsException 횟수를 다 썼을 때. 막힌 동안의 요청은 기간을 늘리지 않는다
	 */
	public void acquire(String clientAddress) {
		Instant now = clock.instant();
		removeFinished(now);

		Attempts attempts = attemptsByAddress.compute(clientAddress, (address, previous) -> {
			if (previous == null || previous.isOver(now)) {
				return new Attempts(1, now.plus(window));
			}
			// 한도 + 2 에서 멈춘다: 한도 + 1(막힌 첫 요청)일 때만 로그를 남기고, 그 뒤로는 셀 필요가 없다
			return new Attempts(Math.min(previous.count() + 1, maxAttempts + 2), previous.windowEnd());
		});

		if (attempts.count() > maxAttempts) {
			if (attempts.count() == maxAttempts + 1) {
				log.warn("로그인 시도가 너무 많아 막습니다 (address={}, 해제 {})", clientAddress, attempts.windowEnd());
			}
			throw new TooManyLoginAttemptsException(Duration.between(now, attempts.windowEnd()));
		}
	}

	/** 로그인 성공: 이 주소의 기록을 지운다 */
	public void reset(String clientAddress) {
		attemptsByAddress.remove(clientAddress);
	}

	private void removeFinished(Instant now) {
		if (attemptsByAddress.size() >= CLEANUP_SIZE) {
			attemptsByAddress.values().removeIf(attempts -> attempts.isOver(now));
		}
	}
}
