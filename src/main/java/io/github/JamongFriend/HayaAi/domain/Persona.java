package io.github.JamongFriend.HayaAi.domain;

import java.util.List;

/**
 * 비서의 캐릭터 정보 (이름, 역할, 성격, 말투, 호칭, 예시 대사).
 *
 * 바뀌어도 되는 "캐릭터"만 담는다. 기능 동작에 필요한 규칙(도구 사용 등)은 여기 넣지 않는다.
 * 값은 application.yml 의 haya.persona 에서 읽어 온다 (PersonaConfig 참고).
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
