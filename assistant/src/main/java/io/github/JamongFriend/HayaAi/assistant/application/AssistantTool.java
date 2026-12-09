package io.github.JamongFriend.HayaAi.assistant.application;

/**
 * LLM에게 제공할 도구 클래스 표시용 인터페이스.
 *
 * 이 인터페이스를 구현한 빈의 @Tool 메서드는 AssistantService 가 자동으로 LLM에 등록한다.
 * 새 도구를 추가할 때 AssistantService 를 고칠 필요가 없고,
 * 서비스 계층이 바깥 계층(presentation)의 구체 클래스에 의존하지 않게 된다.
 */
public interface AssistantTool {
}
