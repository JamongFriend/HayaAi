package io.github.JamongFriend.HayaAi.auth.presentation.controller;

import io.github.JamongFriend.HayaAi.auth.TestAuthValues;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.PASSWORD;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 로그인 시도 제한이 API 응답(429)까지 이어지는지. 횟수·기간은 설정을 적지 않아 기본값(5번, 15분)이다 */
@SpringBootTest(properties = {
		"haya.auth.username=" + TestAuthValues.USERNAME,
		"haya.auth.password-hash=" + TestAuthValues.PASSWORD_HASH,
		"haya.auth.jwt.secret=" + TestAuthValues.JWT_SECRET,
		"haya.auth.jwt.issuer=" + TestAuthValues.ISSUER,
		"haya.auth.jwt.access-token-ttl=30m"
})
@AutoConfigureMockMvc
class LoginAttemptApiTest {

	@Autowired
	private MockMvc mockMvc;

	private ResultActions login(String address, String password, String forwardedFor) throws Exception {
		return mockMvc.perform(post("/api/auth/login")
				.with(request -> {
					request.setRemoteAddr(address);
					return request;
				})
				.header("X-Forwarded-For", forwardedFor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": \"" + USERNAME + "\", \"password\": \"" + password + "\"}"));
	}

	@Test
	void 다섯_번_틀리면_429이고_헤더를_바꿔도_못_피하며_다른_주소는_로그인된다() throws Exception {
		for (int i = 0; i < 5; i++) {
			login("203.0.113.1", "wrong", "198.51.100." + i).andExpect(status().isUnauthorized());
		}

		String retryAfter = login("203.0.113.1", PASSWORD, "198.51.100.99")
				.andExpect(status().isTooManyRequests())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("로그인 시도가 너무 많습니다. 잠시 후 다시 시도해 주세요"))
				.andReturn().getResponse().getHeader("Retry-After");
		assertThat(Long.parseLong(retryAfter)).isBetween(1L, 900L);

		login("203.0.113.2", PASSWORD, "198.51.100.99").andExpect(status().isOk());
	}
}
