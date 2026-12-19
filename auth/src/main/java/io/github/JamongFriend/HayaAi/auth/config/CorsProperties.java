package io.github.JamongFriend.HayaAi.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * 다른 주소(출처)의 화면에서 이 서버의 API 를 부르는 것을 허락할지. 실행 앱 application.yml 의 haya.auth.cors.*
 *
 * - allowedOrigins: 허락할 화면의 주소. 비어 있으면 같은 주소의 화면만 부를 수 있다
 *
 * 앱(PC·안드로이드)은 화면이 앱 안에 있어서 화면 주소와 서버 주소가 다르다 → 브라우저 엔진이 CORS 로 막으므로 허락이 필요하다.
 */
@ConfigurationProperties(prefix = "haya.auth.cors")
public record CorsProperties(@DefaultValue List<String> allowedOrigins) {

	public CorsProperties {
		allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
		if (allowedOrigins.contains("*")) {
			throw new IllegalStateException("모든 주소(*)는 허용할 수 없습니다. 화면의 주소를 적으세요 (haya.auth.cors.allowed-origins)");
		}
	}
}
