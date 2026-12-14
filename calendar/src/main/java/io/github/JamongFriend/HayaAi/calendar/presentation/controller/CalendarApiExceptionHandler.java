package io.github.JamongFriend.HayaAi.calendar.presentation.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 캘린더 API 오류 응답을 표준 형식(RFC 9457 Problem Details)으로 통일한다.
 *
 * 예: 400 { "type": "about:blank", "title": "Bad Request", "status": 400, "detail": "내용은 비어 있을 수 없습니다" }
 *
 * - 도메인/서비스 검증 실패 (IllegalArgumentException) → 400
 * - 없는 항목                                         → 404
 * - 잘못된 JSON, 날짜 형식 오류, 필수 파라미터 누락   → 400 (ResponseEntityExceptionHandler 가 처리)
 *
 * basePackageClasses 로 범위를 캘린더 컨트롤러로 한정한다 (다른 모듈의 API에 영향 없음).
 */
@RestControllerAdvice(basePackageClasses = CalendarEntryController.class)
public class CalendarApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalid(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(CalendarEntryNotFoundException.class)
    public ProblemDetail handleNotFound(CalendarEntryNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
