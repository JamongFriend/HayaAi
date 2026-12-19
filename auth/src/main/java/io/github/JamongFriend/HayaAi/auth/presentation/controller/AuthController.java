package io.github.JamongFriend.HayaAi.auth.presentation.controller;

import io.github.JamongFriend.HayaAi.auth.application.AuthService;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.LoginRequest;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.LoginResponse;
import io.github.JamongFriend.HayaAi.auth.presentation.dto.RefreshTokenRequest;
import jakarta.servlet.http.HttpServletRequest;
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
 * 실패 예외는 여기서 잡지 않는다 → AuthApiExceptionHandler 가 401 · 429 로 바꾼다.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	/**
	 * 시도 제한에 쓸 IP 는 getRemoteAddr() 로만 얻는다. X-Forwarded-For 헤더를 직접 읽으면 공격자가 값을 바꿔 가며 제한을 피한다.
	 * 배포에서 프록시(Caddy) 뒤에 둘 때는 server.forward-headers-strategy=native 로, 믿는 프록시의 헤더만 톰캣이 반영하게 한다
	 */
	@PostMapping("/login")
	public LoginResponse login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
		return LoginResponse.from(
				authService.login(request.userId(), request.password(), httpRequest.getRemoteAddr()));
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
