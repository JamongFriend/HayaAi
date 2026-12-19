package io.github.JamongFriend.HayaAi.auth.presentation;

import io.github.JamongFriend.HayaAi.auth.ProtectedTestController;
import io.github.JamongFriend.HayaAi.auth.TestAuthValues;
import io.github.JamongFriend.HayaAi.auth.config.CorsProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 앱 안의 화면(http://tauri.localhost)이 다른 주소에 있는 이 서버를 부를 수 있는지 */
@SpringBootTest(properties = {
		"haya.auth.username=" + TestAuthValues.USERNAME,
		"haya.auth.password-hash=" + TestAuthValues.PASSWORD_HASH,
		"haya.auth.jwt.secret=" + TestAuthValues.JWT_SECRET,
		"haya.auth.jwt.issuer=" + TestAuthValues.ISSUER,
		"haya.auth.jwt.access-token-ttl=30m",
		"haya.auth.cors.allowed-origins=" + CorsTest.APP
})
@AutoConfigureMockMvc
class CorsTest {

	static final String APP = "http://tauri.localhost";
	private static final String ALLOW_ORIGIN = "Access-Control-Allow-Origin";

	@Autowired
	private MockMvc mockMvc;

	/** 브라우저가 진짜 요청 전에 보내는 확인 요청. 토큰이 실려 있지 않다 */
	private ResultActions preflight(String origin, String method) throws Exception {
		return mockMvc.perform(options(ProtectedTestController.PATH)
				.header("Origin", origin)
				.header("Access-Control-Request-Method", method)
				.header("Access-Control-Request-Headers", "authorization,content-type"));
	}

	@Test
	void 앱_화면의_확인_요청은_토큰_없이도_통과한다() throws Exception {
		for (String method : List.of("GET", "POST", "PUT", "DELETE")) {
			preflight(APP, method)
					.andExpect(status().isOk())
					.andExpect(header().string(ALLOW_ORIGIN, APP))
					.andExpect(header().string("Access-Control-Allow-Methods", containsString(method)))
					.andExpect(header().string("Access-Control-Allow-Headers", containsStringIgnoringCase("authorization")));
		}
	}

	/** 401 에 CORS 헤더가 없으면 화면은 상태 코드를 읽지 못하고 "연결 실패" 로 안다 → 토큰 갱신이 안 된다 */
	@Test
	void 토큰이_만료된_401도_앱_화면이_읽을_수_있다() throws Exception {
		mockMvc.perform(get(ProtectedTestController.PATH).header("Origin", APP))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(ALLOW_ORIGIN, APP));
	}

	@Test
	void 허락하지_않은_주소는_막는다() throws Exception {
		preflight("https://evil.example", "GET")
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist(ALLOW_ORIGIN));
	}

	@Test
	void 서버와_같은_주소의_화면은_설정에_없어도_된다() throws Exception {
		mockMvc.perform(post("/api/auth/logout").header("Origin", "http://localhost")   // MockMvc 의 서버 주소
						.contentType("application/json").content("{}"))
				.andExpect(status().isNoContent());
	}

	@Test
	void 모든_주소를_허용하는_설정은_거부한다() {
		assertThatThrownBy(() -> new CorsProperties(List.of("*"))).isInstanceOf(IllegalStateException.class);
	}
}
