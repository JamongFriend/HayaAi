package io.github.JamongFriend.HayaAi.assistant.domain;

/**
 * [LLM 호출 기록] 호출마다 비용(토큰), 지연 시간, 성공/실패를 남긴다. (선택, 운영 지표)
 *
 * 왜 필요한가 (면접 포인트)
 * - "LLM 연동을 백엔드 관점에서 설계했다"를 실제 데이터로 보여줄 수 있다
 *   예: 하루 토큰 사용량, 평균 응답 시간, 실패율, 도구 호출 횟수
 * - 비용 이상 증가, 응답 지연, 키 오류 같은 문제를 기록으로 추적할 수 있다
 *
 * 기록 위치
 * - AssistantService 에서 LLM 호출 전후로 시간을 재고, 응답 메타데이터의 토큰 사용량을 저장
 * - 실패해도 기록은 남긴다 (실패 원인 분석용)
 * - 기록 저장이 실패해도 대화는 계속되어야 한다 (기록 때문에 본 기능이 죽으면 안 됨)
 *
 * 예정 필드 (구현 시 @Entity)
 * - Long id
 * - String model              사용한 모델 (예: gemini-2.5-flash)
 * - Integer promptTokens
 * - Integer completionTokens
 * - long latencyMs
 * - boolean success
 * - String errorType          실패 시 원인 분류 (키 오류, 타임아웃 등)
 * - LocalDateTime calledAt
 */
public class LlmCallLog {
}
