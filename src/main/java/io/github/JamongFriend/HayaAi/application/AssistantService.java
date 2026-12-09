package io.github.JamongFriend.HayaAi.application;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * LLM과 대화하는 핵심 서비스.
 *
 * ChatClient 는 Spring AI의 공통 인터페이스라서,
 * 의존성(starter)과 API 키만 바꾸면 Gemini ↔ Claude ↔ Ollama(로컬)로 교체된다.
 * 도구는 AssistantTool 을 구현한 빈을 모두 주입받아 등록하므로, 도구가 늘어나도 이 클래스는 그대로 둔다.
 */
@Service
public class AssistantService {

    private static final String SYSTEM_PROMPT = """
            너의 이름은 하야사카 아이(Hayasaka Ai)이고, 사용자의 PC에서 동작하는 개인 비서야.
            - 한국어로 짧고 명확하게 답해.
            - 할 일, 날짜와 관련된 질문은 추측하지 말고 반드시 제공된 도구를 사용해.
            - 도구 실행 결과를 사용자가 읽기 쉽게 정리해서 알려줘.
            """;

    private final ChatClient chatClient;

    public AssistantService(ChatClient.Builder builder, List<AssistantTool> tools) {
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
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
        return ask("오늘 날짜를 확인하고, 남은 할 일 중 마감이 가까운 것 위주로 오늘의 브리핑을 해줘.");
    }
}
