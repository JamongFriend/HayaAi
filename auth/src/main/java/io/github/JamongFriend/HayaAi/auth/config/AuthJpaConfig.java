package io.github.JamongFriend.HayaAi.auth.config;

import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.context.annotation.Configuration;

/**
 * auth 모듈의 엔티티·리포지토리를 JPA 가 찾게 한다.
 *
 * 스프링 부트는 엔티티와 리포지토리를 @SpringBootApplication 클래스의 패키지에서만 찾는다.
 * - app-hayaai: 실행 클래스가 …HayaAi 라서 …HayaAi.auth 도 포함 → 이 설정 없이도 된다
 * - app-calendar: 실행 클래스가 …HayaAi.calendar 라서 auth 가 빠진다 → 이 설정이 필요하다
 *
 * @EntityScan·@EnableJpaRepositories 를 쓰지 않는 이유: 그것들은 기본 스캔 위치를 "대체" 해서
 * calendar 의 엔티티를 못 찾게 된다. @AutoConfigurationPackage 는 스캔 위치에 auth 패키지를 "추가" 한다.
 */
@Configuration
@AutoConfigurationPackage(basePackages = "io.github.JamongFriend.HayaAi.auth")
public class AuthJpaConfig {
}
