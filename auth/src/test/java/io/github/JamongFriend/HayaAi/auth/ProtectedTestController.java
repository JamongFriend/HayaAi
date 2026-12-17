package io.github.JamongFriend.HayaAi.auth;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 테스트 전용 보호 API. auth 모듈에는 로그인 말고 API 가 없어서, "토큰이 있으면 통과하는지" 를 볼 대상으로 둔다.
 * 실제 앱에서는 calendar 의 /api/entries 같은 API 가 이 자리다. 테스트 소스에만 있어 배포 jar 에 들어가지 않는다.
 */
@RestController
public class ProtectedTestController {

	public static final String PATH = "/api/test/me";

	/** 필터가 기록한 인증 정보가 컨트롤러까지 전달되는지 보려고 아이디를 돌려준다 */
	@GetMapping(PATH)
	public Map<String, String> me(Authentication authentication) {
		return Map.of("userId", authentication.getName());
	}
}
