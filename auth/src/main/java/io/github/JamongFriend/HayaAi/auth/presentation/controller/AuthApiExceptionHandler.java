package io.github.JamongFriend.HayaAi.auth.presentation.controller;

import io.github.JamongFriend.HayaAi.auth.application.InvalidRefreshTokenException;
import io.github.JamongFriend.HayaAi.auth.application.TooManyLoginAttemptsException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 인증 API 오류 응답을 표준 형식(RFC 9457 Problem Details)으로 통일한다. 캘린더의 CalendarApiExceptionHandler 와 같은 방식.
 *
 * 예: 401 { "type": "about:blank", "title": "Unauthorized", "status": 401, "detail": "아이디 또는 비밀번호가 올바르지 않습니다" }
 *
 * - 로그인 실패 (AuthenticationException)        → 401
 * - 갱신 실패 (InvalidRefreshTokenException)   → 401
 * - 로그인 시도 초과 (TooManyLoginAttemptsException) → 429 + Retry-After
 * - 잘못된 JSON 등 요청 형식 오류                → 400 (ResponseEntityExceptionHandler 가 처리)
 *
 * basePackageClasses 로 범위를 인증 컨트롤러로 한정한다 (캘린더 API 에 영향 없음).
 */
@RestControllerAdvice(basePackageClasses = AuthController.class)
public class AuthApiExceptionHandler extends ResponseEntityExceptionHandler {

	/**
	 * 실패 이유와 상관없이 늘 같은 문구를 쓴다.
	 * e.getMessage() 를 그대로 내보내면 "계정이 잠겼습니다" 처럼 계정 상태가 드러날 수 있다.
	 */
	@ExceptionHandler(AuthenticationException.class)
	public ProblemDetail handleAuthenticationFailed(AuthenticationException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다");
	}

	/** 이유(만료, 폐기, 재사용)는 구분하지 않는다. 클라이언트가 할 일은 모두 같다: 다시 로그인 */
	@ExceptionHandler(InvalidRefreshTokenException.class)
	public ProblemDetail handleInvalidRefreshToken(InvalidRefreshTokenException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "로그인이 만료되었습니다. 다시 로그인해 주세요");
	}

	/** Retry-After: 다시 시도할 수 있을 때까지 남은 초 (HTTP 표준 헤더). 올림해서 너무 일찍 다시 오지 않게 한다 */
	@ExceptionHandler(TooManyLoginAttemptsException.class)
	public ResponseEntity<ProblemDetail> handleTooManyLoginAttempts(TooManyLoginAttemptsException e) {
		long seconds = e.getRetryAfter().plusMillis(999).toSeconds();
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
				.header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds))
				.body(ProblemDetail.forStatusAndDetail(
						HttpStatus.TOO_MANY_REQUESTS, "로그인 시도가 너무 많습니다. 잠시 후 다시 시도해 주세요"));
	}
}
