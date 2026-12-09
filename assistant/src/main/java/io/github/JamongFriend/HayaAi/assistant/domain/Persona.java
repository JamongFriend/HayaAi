package io.github.JamongFriend.HayaAi.assistant.domain;

import java.util.List;

/**
 * 비서의 캐릭터 정보 (이름, 역할, 성격, 말투, 호칭, 예시 대사).
 *
 * 바뀌어도 되는 "캐릭터"만 담는다. 기능 동작에 필요한 규칙(도구 사용 등)은 여기 넣지 않는다.
 * 값은 캐릭터 파일(resources/personas/*.yml)의 haya.persona 에서 읽어 온다 (config/PersonaConfig 참고).
 *
 * 하야사카 아이는 이 틀로 만든 객체 하나일 뿐이다. 캐릭터끼리 다른 건 동작이 아니라 값이라서
 * 상속 대신 캐릭터 파일만 바꿔 다른 캐릭터를 만든다.
 *
 * 보강 예정 (5단계 음성)
 * - Voice voice: 목소리는 캐릭터의 속성이므로 Persona 가 필드로 갖는다
 *   Voice 는 독립 엔티티가 아니라 값 객체(domain/Voice, record 예정): engine(VOICEVOX 등), speakerId, speed
 *   → 캐릭터 파일을 바꾸면 목소리도 함께 바뀐다
 * - 음성을 켤지 끌지 → Setting.voice.enabled (VoiceSettings)
 * - 실제 음성 합성(TTS)/인식(STT) 엔진 연동 → infrastructure
 */
public record Persona(
        String name,
        String role,
        String personality,
        String tone,
        String userTitle,
        List<String> sampleLines
) {
    public Persona {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("persona.name 은 필수입니다");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("persona.role 은 필수입니다");
        }
        sampleLines = (sampleLines == null) ? List.of() : List.copyOf(sampleLines);
    }
}
