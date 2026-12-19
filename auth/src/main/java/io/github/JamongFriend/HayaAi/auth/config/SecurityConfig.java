package io.github.JamongFriend.HayaAi.auth.config;

import io.github.JamongFriend.HayaAi.auth.application.AccessTokenProvider;
import io.github.JamongFriend.HayaAi.auth.presentation.filter.JwtAuthenticationFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableConfigurationProperties({AuthProperties.class, JwtProperties.class,
        RefreshTokenProperties.class, LoginAttemptProperties.class, CorsProperties.class})
public class SecurityConfig {
    /**
     * 요청이 지나가는 보안 규칙.
     * JwtAuthenticationFilter 가 토큰으로 "누구인가" 를 정하고 → authorizeHttpRequests 가 "들어와도 되는가" 를 정하고
     * → 막히면 401 엔트리포인트가 응답한다.
     * 필터는 빈으로 두지 않고 여기서 만든다 (빈이면 서블릿 필터로도 자동 등록돼 두 번 실행됨).
     * 자리는 UsernamePasswordAuthenticationFilter 앞: 스프링 시큐리티의 인증 필터들이 모인 곳이라, 인가 검사보다 먼저 실행된다.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AccessTokenProvider tokenProvider,
                                                   CorsProperties corsProperties) throws Exception {
        return http.cors(cors -> cors.configurationSource(corsSource(corsProperties)))
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 갱신·로그아웃도 연다: 액세스 토큰이 만료된 뒤에 부르는 주소라서, 리프레시 토큰이 대신 증명한다
                        .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
                        .requestMatchers("/error", "/", "/index.html", "/assets/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling((ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))))
                .addFilterBefore(new JwtAuthenticationFilter(tokenProvider), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /**
     * 다른 주소의 화면(앱)에 허락하는 것. 보안 필터 체인에 넣는 이유: 브라우저가 먼저 보내는 확인 요청(OPTIONS)에는
     * 토큰이 없어서, 인가 검사보다 앞에서 답하지 않으면 401 로 막힌다.
     * 쿠키는 쓰지 않으므로(토큰은 Authorization 헤더) allowCredentials 는 켜지 않는다.
     */
    private static CorsConfigurationSource corsSource(CorsProperties properties) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.allowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        cors.setMaxAge(Duration.ofHours(1));   // 이 시간 동안은 확인 요청을 다시 보내지 않는다
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 로그인 검사기. AuthService 가 아이디·비밀번호를 넘기면 맞는지 판단한다.
     *
     * ProviderManager(관리자) → DaoAuthenticationProvider(아이디·비밀번호 방식 담당)
     *   ├ UserDetailsService : 아이디로 사용자(저장된 해시)를 찾고
     *   └ PasswordEncoder    : 입력한 비밀번호와 해시를 비교한다
     * 틀리면 BadCredentialsException (아이디가 없을 때도 같은 예외로 바뀐다)
     */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}
