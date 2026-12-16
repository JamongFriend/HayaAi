package io.github.JamongFriend.HayaAi.auth.presentation.controller;

import io.github.JamongFriend.HayaAi.auth.application.AuthService;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.LoginRequest;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.LoginResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 로그인 API. 요청 JSON 을 꺼내 AuthService 에 넘기고, 결과를 응답 JSON 으로 바꾸는 것만 한다.
 *
 * 주소는 SecurityConfig 의 permitAll("/api/auth/login") 과 똑같아야 한다 (다르면 로그인 요청부터 401).
 * 실패(BadCredentialsException)는 여기서 잡지 않는다 → 예외 처리기가 401 로 바꾼다.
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
}
