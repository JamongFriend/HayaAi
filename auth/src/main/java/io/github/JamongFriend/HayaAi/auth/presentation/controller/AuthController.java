package io.github.JamongFriend.HayaAi.auth.presentation.controller;

import io.github.JamongFriend.HayaAi.auth.application.AuthService;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.LoginRequest;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.LoginResponse;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.RefreshTokenRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 로그인 · 갱신 · 로그아웃 API. 요청 JSON 을 꺼내 AuthService 에 넘기고, 결과를 응답 JSON 으로 바꾸는 것만 한다.
 *
 * 세 주소 모두 SecurityConfig 의 permitAll 과 똑같아야 한다 (다르면 요청부터 401).
 * 실패 예외는 여기서 잡지 않는다 → AuthApiExceptionHandler 가 401 로 바꾼다.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	public LoginResponse login(@RequestBody LoginRequest request) {
		return LoginResponse.from(authService.login(request.userId(), request.password()));
	}

	@PostMapping("/refresh")
	public LoginResponse refresh(@RequestBody RefreshTokenRequest request) {
		return LoginResponse.from(authService.refresh(request.refreshToken()));
	}

	/** 돌려줄 내용이 없으므로 204. 이미 로그아웃한 토큰이어도 204 */
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(@RequestBody RefreshTokenRequest request) {
		authService.logout(request.refreshToken());
	}
}
