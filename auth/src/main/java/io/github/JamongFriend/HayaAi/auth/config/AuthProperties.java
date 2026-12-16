package io.github.JamongFriend.HayaAi.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 로그인 계정 (개인용, 계정 1개).
 *
 * 비밀번호는 원문이 아니라 BCrypt 해시만 받는다 → 설정 파일·환경변수가 유출돼도 비밀번호 원문은 드러나지 않는다.
 * 값은 실행 앱 application.yml 의 haya.auth.* ← 환경변수 AUTH_USERNAME, AUTH_PASSWORD_HASH (.env 가능).
 *
 * 값이 비었거나 해시 형식이 아니면 앱 시작 때 바로 실패시킨다.
 * (계정 없이 켜진 서버는 아무도 로그인할 수 없으니, 요청이 올 때가 아니라 시작할 때 알아채는 편이 낫다)
 */
@ConfigurationProperties(prefix = "haya.auth")
public record AuthProperties(String username, String passwordHash) {

	public AuthProperties {
		if (username == null || username.isBlank()) {
			throw new IllegalStateException("로그인 아이디가 없습니다. 환경변수 AUTH_USERNAME 을 설정하세요");
		}
		if (passwordHash == null || !passwordHash.startsWith("$2")) {
			throw new IllegalStateException("로그인 비밀번호 해시가 없거나 BCrypt 형식($2a$...)이 아닙니다. 환경변수 AUTH_PASSWORD_HASH 를 설정하세요");
		}
	}
}
