package io.github.JamongFriend.HayaAi.auth.presentation.controller;

import com.jayway.jsonpath.JsonPath;
import io.github.JamongFriend.HayaAi.auth.ProtectedTestController;
import io.github.JamongFriend.HayaAi.auth.TestAuthValues;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.http.HttpHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.PASSWORD;
import static io.github.JamongFriend.HayaAi.auth.TestAuthValues.USERNAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 로그인 API + 토큰으로 보호 API 접근 통합 테스트: 보안 필터 체인 + 컨트롤러 + 서비스 + 진짜 JWT 발급·검증까지 (서버 없이 MockMvc, DB 는 H2).
 * 계정·키는 .env 대신 테스트 전용 값을 properties 로 넣는다.
 */
@SpringBootTest(properties = {
		"haya.auth.username=" + TestAuthValues.USERNAME,
		"haya.auth.password-hash=" + TestAuthValues.PASSWORD_HASH,
		"haya.auth.jwt.secret=" + TestAuthValues.JWT_SECRET,
		"haya.auth.jwt.issuer=" + TestAuthValues.ISSUER,
		"haya.auth.jwt.access-token-ttl=30m",
		"haya.auth.login-attempt.max-attempts=1000"   // 테스트가 모두 같은 주소라서 사실상 끈다. 제한은 LoginAttemptApiTest 에서
})
@AutoConfigureMockMvc
class AuthApiTest {

	private static final String LOGIN = "/api/auth/login";
	private static final String FAILED = "아이디 또는 비밀번호가 올바르지 않습니다";

	@Autowired
	private MockMvc mockMvc;

	private ResultActions login(String json) throws Exception {
		return mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private static String body(String userId, String password) {
		return """
				{"userId": "%s", "password": "%s"}""".formatted(userId, password);
	}

	@Test
	void 로그인에_성공하면_아이디와_Bearer_액세스_토큰과_만료시각을_준다() throws Exception {
		String response = login(body(USERNAME, PASSWORD))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(USERNAME))
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.accessToken").isString())
				.andExpect(jsonPath("$.expiresAt").isString())
				.andReturn().getResponse().getContentAsString();

		String token = JsonPath.read(response, "$.accessToken");
		Instant expiresAt = Instant.parse(JsonPath.read(response, "$.expiresAt"));   // ISO-8601(UTC) 문자열

		Claims claims = Jwts.parser()
				.verifyWith(Keys.hmacShaKeyFor(Base64.getDecoder().decode(TestAuthValues.JWT_SECRET)))
				.build().parseSignedClaims(token).getPayload();
		assertThat(claims.getSubject()).isEqualTo(USERNAME);
		assertThat(claims.getIssuer()).isEqualTo(TestAuthValues.ISSUER);
		assertThat(claims.getExpiration().toInstant()).isEqualTo(expiresAt);
		assertThat(Duration.between(claims.getIssuedAt().toInstant(), expiresAt)).isEqualTo(Duration.ofMinutes(30));
	}

	@Test
	void 토큰이_담긴_응답은_캐시하지_않는다() throws Exception {
		login(body(USERNAME, PASSWORD))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", containsString("no-store")));
	}

	@Test
	void 연달아_로그인해도_매번_성공한다() throws Exception {
		login(body(USERNAME, PASSWORD)).andExpect(status().isOk());
		login(body(USERNAME, PASSWORD)).andExpect(status().isOk());
	}

	@Test
	void 비밀번호가_틀리면_401_ProblemDetail() throws Exception {
		login(body(USERNAME, "wrong"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").value(FAILED))
				.andExpect(jsonPath("$.accessToken").doesNotExist());
	}

	@Test
	void 없는_아이디도_틀린_비밀번호와_똑같은_응답이다() throws Exception {
		String wrongPassword = login(body(USERNAME, "wrong"))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();
		String unknownUser = login(body("nobody", PASSWORD))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();

		assertThat(unknownUser).isEqualTo(wrongPassword);   // 응답만 보고 계정이 있는지 알 수 없어야 한다
	}

	@Test
	void 아이디와_비밀번호가_없으면_401() throws Exception {
		login("{}")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value(FAILED));
	}

	@Test
	void 깨진_JSON이면_400_ProblemDetail() throws Exception {
		login("{\"userId\":")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void 토큰_없이_다른_API를_부르면_401() throws Exception {
		// 컨트롤러가 있든 없든 보안 필터가 앞에서 막는다
		mockMvc.perform(get("/api/entries"))
				.andExpect(status().isUnauthorized());
	}

	// ── 토큰으로 보호 API 접근 (JWT 필터) ──

	private String loginForToken() throws Exception {
		String response = login(body(USERNAME, PASSWORD))
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.accessToken");
	}

	private ResultActions callProtected(String authorizationHeader) throws Exception {
		return mockMvc.perform(get(ProtectedTestController.PATH).header(HttpHeaders.AUTHORIZATION, authorizationHeader));
	}

	@Test
	void 로그인해서_받은_토큰이면_보호_API를_통과하고_컨트롤러가_사용자를_안다() throws Exception {
		callProtected("Bearer " + loginForToken())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(USERNAME));
	}

	@Test
	void 토큰_없이_보호_API를_부르면_401() throws Exception {
		mockMvc.perform(get(ProtectedTestController.PATH))
				.andExpect(status().isUnauthorized());
	}

	/** 위조·만료·다른 발급자 같은 경우별 확인은 JwtProviderTest(단위)에서 한다. 여기서는 "검증 실패가 401 로 이어지는가" 만 대표로 본다 */
	@Test
	void 검증에_실패한_토큰이면_401() throws Exception {
		String token = loginForToken();
		char last = token.charAt(token.length() - 1);
		String tampered = token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A');

		callProtected("Bearer " + tampered)
				.andExpect(status().isUnauthorized());
	}

	@Test
	void 요청마다_검증하므로_인증이_다음_요청에_남지_않는다() throws Exception {
		callProtected("Bearer " + loginForToken()).andExpect(status().isOk());

		mockMvc.perform(get(ProtectedTestController.PATH))   // 세션 없음(STATELESS) → 토큰 없으면 다시 401
				.andExpect(status().isUnauthorized());
	}

	// ── 갱신 · 로그아웃 (리프레시 토큰). 만료 등 경우별 확인은 RefreshTokenServiceTest 에서 한다 ──

	private ResultActions postRefreshToken(String path, String refreshToken) throws Exception {
		return mockMvc.perform(post(path)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"refreshToken\": \"" + refreshToken + "\"}"));
	}

	private ResultActions refresh(String refreshToken) throws Exception {
		return postRefreshToken("/api/auth/refresh", refreshToken);
	}

	private static String read(ResultActions result, String path) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
	}

	private String loginForRefreshToken() throws Exception {
		return read(login(body(USERNAME, PASSWORD)), "$.refreshToken");
	}

	@Test
	void 로그인_응답에_리프레시_토큰과_만료_시각이_있다() throws Exception {
		login(body(USERNAME, PASSWORD))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshTokenExpiresAt").isNotEmpty());
	}

	@Test
	void 액세스_토큰_없이_갱신할_수_있고_새_토큰으로_보호_API를_통과한다() throws Exception {
		String old = loginForRefreshToken();

		ResultActions result = refresh(old).andExpect(status().isOk());

		assertThat(read(result, "$.refreshToken")).isNotEqualTo(old);
		callProtected("Bearer " + read(result, "$.accessToken"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(USERNAME));
	}

	/** 401 을 응답하면서도 폐기는 커밋되어야 한다 (예외 때문에 롤백되면 next 가 계속 통과해 이 테스트가 깨진다) */
	@Test
	void 사용한_토큰이_다시_오면_401이고_새로_받은_토큰도_못_쓴다() throws Exception {
		String old = loginForRefreshToken();
		String next = read(refresh(old), "$.refreshToken");

		refresh(old).andExpect(status().isUnauthorized());

		refresh(next).andExpect(status().isUnauthorized());
	}

	@Test
	void 모르는_토큰으로_갱신하면_로그인_실패와_다른_문구의_401() throws Exception {
		refresh("unknown")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("로그인이 만료되었습니다. 다시 로그인해 주세요"));
	}

	@Test
	void 토큰_값이_없으면_갱신은_401() throws Exception {
		mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void 로그아웃하면_204이고_그_토큰으로_갱신할_수_없다() throws Exception {
		String token = loginForRefreshToken();

		postRefreshToken("/api/auth/logout", token).andExpect(status().isNoContent());
		postRefreshToken("/api/auth/logout", token).andExpect(status().isNoContent());   // 두 번 불러도 같다

		refresh(token).andExpect(status().isUnauthorized());
	}

	@Test
	void 한_기기에서_로그아웃해도_다른_기기의_로그인은_유지된다() throws Exception {
		String pc = loginForRefreshToken();
		String phone = loginForRefreshToken();

		postRefreshToken("/api/auth/logout", pc).andExpect(status().isNoContent());

		refresh(phone).andExpect(status().isOk());
	}
}
