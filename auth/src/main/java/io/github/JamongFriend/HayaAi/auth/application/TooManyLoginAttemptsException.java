package io.github.JamongFriend.HayaAi.auth.application;

import java.time.Duration;

/** 로그인 시도가 너무 많다. retryAfter 만큼 지나면 다시 시도할 수 있다 */
public class TooManyLoginAttemptsException extends RuntimeException {

	private final Duration retryAfter;

	public TooManyLoginAttemptsException(Duration retryAfter) {
		super("로그인 시도가 너무 많습니다");
		this.retryAfter = retryAfter;
	}

	public Duration getRetryAfter() {
		return retryAfter;
	}
}
