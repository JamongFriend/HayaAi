package io.github.JamongFriend.HayaAi.assistant.domain;

/**
 * [대화 기록] 비서가 이전 대화를 기억하기 위한 메시지 한 건. (로드맵 5단계, 기존 ChatBot 대체)
 *
 * "챗봇" 자체는 도메인이 아니라 기능이다
 * - 대화하기(LLM 호출)            → application/AssistantService
 * - 말을 거는 수단 (채팅, 음성 인식) → presentation (ConsoleChatRunner, 추후 음성 입구)
 * - 음성 인식(STT) 엔진 연동        → infrastructure
 * 이 클래스는 그중 "저장해야 하는 것" = 주고받은 메시지만 담당한다.
 *
 * 왜 필요한가
 * - 지금은 매 질문이 독립적이라 "아까 말한 그거"를 비서가 모른다
 * - 최근 메시지를 함께 보내면 문맥을 이어갈 수 있다 (Spring AI Chat Memory 연동 검토)
 * - 토큰 비용 때문에 전부 보내지 않고 최근 N개만 보낸다
 *
 * 예정 필드 (구현 시 @Entity)
 * - Long id
 * - String conversationId   대화 묶음 (예: 실행 세션 단위)
 * - MessageRole role        USER / ASSISTANT
 * - String content
 * - LocalDateTime createdAt
 */
public class ChatMessage {
}
