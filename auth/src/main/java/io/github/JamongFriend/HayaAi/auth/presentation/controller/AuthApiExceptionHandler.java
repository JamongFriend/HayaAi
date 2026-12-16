package io.github.JamongFriend.HayaAi.auth.presentation.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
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
}
