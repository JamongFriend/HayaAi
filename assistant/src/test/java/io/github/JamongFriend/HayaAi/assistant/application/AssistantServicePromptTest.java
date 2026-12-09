package io.github.JamongFriend.HayaAi.assistant.application;

import io.github.JamongFriend.HayaAi.assistant.domain.Persona;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 시스템 프롬프트 조합 단위 테스트 (스프링/DB/LLM 없이 실행) */
class AssistantServicePromptTest {

    @Test
    void 캐릭터와_규칙이_모두_프롬프트에_들어간다() {
        Persona persona = new Persona("아이", "개인 비서", "차분함", "존댓말", "주인님",
                List.of("추가해 둘게요."));

        String prompt = AssistantService.buildSystemPrompt(persona);

        assertTrue(prompt.contains("너의 이름은 아이이고, 개인 비서이다."));
        assertTrue(prompt.contains("- 성격: 차분함"));
        assertTrue(prompt.contains("- 말투: 존댓말"));
        assertTrue(prompt.contains("\"주인님\""));
        assertTrue(prompt.contains("\"추가해 둘게요.\""));
        assertTrue(prompt.contains("반드시 제공된 도구를 사용한다"));   // 규칙은 항상 포함
    }

    @Test
    void 선택_항목이_비어_있으면_해당_줄을_넣지_않는다() {
        Persona persona = new Persona("아이", "개인 비서", null, " ", null, null);

        String prompt = AssistantService.buildSystemPrompt(persona);

        assertFalse(prompt.contains("성격"));
        assertFalse(prompt.contains("말투:"));
        assertFalse(prompt.contains("부른다"));
        assertFalse(prompt.contains("말투 예시"));
        assertTrue(prompt.contains("[규칙]"));
    }

    @Test
    void 이름이_없으면_생성_시점에_실패한다() {
        assertThrows(IllegalArgumentException.class,
                () -> new Persona(" ", "개인 비서", null, null, null, null));
    }
}
