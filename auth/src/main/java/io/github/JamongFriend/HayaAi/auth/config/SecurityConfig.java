package io.github.JamongFriend.HayaAi.auth.config;

import io.github.JamongFriend.HayaAi.auth.application.AccessTokenProvider;
import io.github.JamongFriend.HayaAi.auth.presentation.filter.JwtAuthenticationFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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

@Configuration
@EnableConfigurationProperties({AuthProperties.class, JwtProperties.class,
        RefreshTokenProperties.class, LoginAttemptProperties.class})
public class SecurityConfig {
    /**
     * 요청이 지나가는 보안 규칙.
     * JwtAuthenticationFilter 가 토큰으로 "누구인가" 를 정하고 → authorizeHttpRequests 가 "들어와도 되는가" 를 정하고
     * → 막히면 401 엔트리포인트가 응답한다.
     * 필터는 빈으로 두지 않고 여기서 만든다 (빈이면 서블릿 필터로도 자동 등록돼 두 번 실행됨).
     * 자리는 UsernamePasswordAuthenticationFilter 앞: 스프링 시큐리티의 인증 필터들이 모인 곳이라, 인가 검사보다 먼저 실행된다.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AccessTokenProvider tokenProvider) throws Exception {
        return http.csrf(csrf -> csrf.disable())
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
