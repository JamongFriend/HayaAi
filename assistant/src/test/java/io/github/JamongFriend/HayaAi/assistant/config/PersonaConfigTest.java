package io.github.JamongFriend.HayaAi.assistant.config;

import io.github.JamongFriend.HayaAi.assistant.domain.Persona;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/** 실제 캐릭터 파일이 Persona 로 바인딩되는지 확인 (DB/LLM 없이 실행) */
class PersonaConfigTest {

    private final PersonaConfig config = new PersonaConfig();

    @Test
    void 하야사카_아이_캐릭터_파일을_Persona로_읽는다() throws IOException {
        MockEnvironment env = new MockEnvironment();
        new YamlPropertySourceLoader()
                .load("hayasaka-ai", new ClassPathResource("personas/hayasaka-ai.yml"))
                .forEach(env.getPropertySources()::addLast);

        Persona persona = config.persona(env);

        assertEquals("하야사카 아이", persona.name());
        assertEquals("주인님", persona.userTitle());
        assertEquals(2, persona.sampleLines().size());
    }

    @Test
    void 캐릭터_설정이_없으면_시작_시점에_실패한다() {
        assertThrows(IllegalStateException.class, () -> config.persona(new MockEnvironment()));
    }
}
