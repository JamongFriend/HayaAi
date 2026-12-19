package io.github.JamongFriend.HayaAi.auth.application;

import io.github.JamongFriend.HayaAi.auth.config.LoginAttemptProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** 로그인 시도 제한: 15분에 3번, 움직일 수 있는 시계로 확인 */
class LoginAttemptLimiterTest {

	private static final int MAX = 3;
	private static final Duration WINDOW = Duration.ofMinutes(15);
	private static final String ADDRESS = "203.0.113.1";

	private static class TestClock extends Clock {
		Instant now = Instant.parse("2026-12-19T00:00:00Z");

		void advance(Duration duration) { now = now.plus(duration); }
		@Override public Instant instant() { return now; }
		@Override public ZoneId getZone() { return ZoneOffset.UTC; }
		@Override public Clock withZone(ZoneId zone) { return this; }
	}

	private final TestClock clock = new TestClock();
	private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(new LoginAttemptProperties(MAX, WINDOW), clock);

	private void useAll() {
		for (int i = 0; i < MAX; i++) {
			limiter.acquire(ADDRESS);
		}
	}

	private Duration blockedFor() {
		return catchThrowableOfType(TooManyLoginAttemptsException.class, () -> limiter.acquire(ADDRESS)).getRetryAfter();
	}

	@Test
	void 한도까지는_통과하고_그다음은_남은_시간과_함께_막는다() {
		useAll();
		clock.advance(Duration.ofMinutes(5));

		assertThat(blockedFor()).isEqualTo(Duration.ofMinutes(10));
	}

	@Test
	void 막힌_동안_계속_시도해도_기간이_늘지_않고_끝나면_풀린다() {
		useAll();
		clock.advance(WINDOW.minusSeconds(1));
		assertThat(blockedFor()).isEqualTo(Duration.ofSeconds(1));
		assertThat(blockedFor()).isEqualTo(Duration.ofSeconds(1));

		clock.advance(Duration.ofSeconds(1));

		assertThatCode(this::useAll).doesNotThrowAnyException();   // 횟수도 처음부터
	}

	@Test
	void 다른_주소는_따로_센다() {
		useAll();

		assertThatCode(() -> limiter.acquire("203.0.113.2")).doesNotThrowAnyException();
	}

	@Test
	void 초기화하면_다시_시도할_수_있다() {
		useAll();
		limiter.reset(ADDRESS);

		assertThatCode(this::useAll).doesNotThrowAnyException();
	}

	@Test
	void 기록을_치울_때_아직_막힌_주소는_남긴다() {
		for (int i = 0; i < 1_000; i++) {
			limiter.acquire("old-" + i);
		}
		clock.advance(Duration.ofMinutes(10));
		useAll();
		clock.advance(Duration.ofMinutes(5));   // old 는 끝났고 ADDRESS 는 10분 남음

		assertThat(blockedFor()).isEqualTo(Duration.ofMinutes(10));
	}

	@Test
	void 동시에_시도해도_한도만큼만_통과한다() throws Exception {
		int threads = 16;
		CyclicBarrier barrier = new CyclicBarrier(threads);
		List<Future<Boolean>> results = new ArrayList<>();
		try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
			for (int i = 0; i < threads; i++) {
				results.add(pool.submit(() -> {
					barrier.await();
					try {
						limiter.acquire(ADDRESS);
						return true;
					} catch (TooManyLoginAttemptsException e) {
						return false;
					}
				}));
			}
		}

		long passed = 0;
		for (Future<Boolean> result : results) {
			if (result.get()) {
				passed++;
			}
		}
		assertThat(passed).isEqualTo(MAX);
	}

	@Test
	void 잘못된_설정이면_만들_수_없다() {
		assertThatThrownBy(() -> new LoginAttemptProperties(0, WINDOW)).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new LoginAttemptProperties(MAX, Duration.ZERO)).isInstanceOf(IllegalStateException.class);
	}
}
