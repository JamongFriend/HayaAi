package io.github.JamongFriend.HayaAi.assistant.application;

import io.github.JamongFriend.HayaAi.assistant.domain.Persona;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * LLM과 대화하는 핵심 서비스.
 *
 * ChatClient 는 Spring AI의 공통 인터페이스라서,
 * 의존성(starter)과 API 키만 바꾸면 Gemini ↔ Claude ↔ Ollama(로컬)로 교체된다.
 * 도구는 AssistantTool 을 구현한 빈을 모두 주입받아 등록하므로, 도구가 늘어나도 이 클래스는 그대로 둔다.
 *
 * 시스템 프롬프트 = 캐릭터(Persona, 설정으로 바꿀 수 있음) + 운영 규칙(RULES, 코드에 고정).
 */
@Service
public class AssistantService {

    /** 기능이 제대로 동작하려면 반드시 지켜야 하는 규칙. 캐릭터 설정과 분리해서 실수로 지워지지 않게 한다. */
    private static final String RULES = """
            [규칙] 캐릭터 설정과 충돌하면 규칙을 우선한다.
            - 한국어로 답한다.
            - 할 일, 일정, 날짜, 시각과 관련된 질문은 추측하지 말고 반드시 제공된 도구를 사용한다.
            - 도구 실행 결과를 사용자가 읽기 쉽게 정리해서 알려준다.
            """;

    private final ChatClient chatClient;

    public AssistantService(ChatClient.Builder builder, List<AssistantTool> tools, Persona persona) {
        this.chatClient = builder
                .defaultSystem(buildSystemPrompt(persona))
                .defaultTools(tools.toArray())   // LLM이 필요하면 각 도구의 @Tool 메서드를 호출함
                .build();
    }

    public String ask(String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }

    /** PC 켰을 때 보여줄 브리핑 (3단계에서 자동 실행에 연결) */
    public String morningBriefing() {
        return ask("현재 날짜와 시각을 확인하고, 오늘의 일정과 할 일, 그리고 지난 날짜에 완료하지 못한 항목을 정리해서 오늘의 브리핑을 해줘.");
    }

    /** 캐릭터 + 규칙으로 시스템 프롬프트를 만든다. 비어 있는 항목은 넣지 않는다 (불필요한 토큰 절약). */
    static String buildSystemPrompt(Persona persona) {
        StringBuilder sb = new StringBuilder();
        sb.append("[캐릭터]\n");
        sb.append("너의 이름은 ").append(persona.name()).append("이고, ").append(persona.role()).append("이다.\n");
        appendIfPresent(sb, "성격", persona.personality());
        appendIfPresent(sb, "말투", persona.tone());
        if (hasText(persona.userTitle())) {
            sb.append("- 사용자를 \"").append(persona.userTitle()).append("\"(이)라고 부른다.\n");
        }
        if (!persona.sampleLines().isEmpty()) {
            sb.append("- 말투 예시 (내용은 따라 하지 말고 말투만 참고한다):\n");
            persona.sampleLines().forEach(line -> sb.append("  - \"").append(line).append("\"\n"));
        }
        sb.append('\n').append(RULES);
        return sb.toString();
    }

    private static void appendIfPresent(StringBuilder sb, String label, String value) {
        if (hasText(value)) {
            sb.append("- ").append(label).append(": ").append(value).append('\n');
        }
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
