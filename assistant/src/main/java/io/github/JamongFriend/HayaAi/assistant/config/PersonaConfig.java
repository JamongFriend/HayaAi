package io.github.JamongFriend.HayaAi.assistant.config;

import io.github.JamongFriend.HayaAi.assistant.domain.Persona;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * 캐릭터 파일(personas/*.yml)의 haya.persona 값을 Persona 객체로 만든다.
 *
 * Binder 로 yml 값을 Persona record 생성자에 바로 넣기 때문에
 * 도메인(Persona)에는 스프링 어노테이션이 필요 없다.
 * 필수 값(name, role)이 비어 있으면 Persona 생성자에서 예외 → 앱 시작 시점에 바로 실패한다.
 */
@Configuration
public class PersonaConfig {

    static final String PREFIX = "haya.persona";

    @Bean
    public Persona persona(Environment environment) {
        return Binder.get(environment)
                .bind(PREFIX, Persona.class)
                .orElseThrow(() -> new IllegalStateException(PREFIX + " 설정이 없습니다. personas/ 의 캐릭터 파일을 확인하세요."));
    }
}
