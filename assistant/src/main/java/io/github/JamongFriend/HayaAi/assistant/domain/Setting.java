package io.github.JamongFriend.HayaAi.assistant.domain;

/**
 * [설정] 사용자가 실행 중에 바꿀 수 있는 선호값. (로드맵 3단계~)
 *
 * 범위: "사용자 선호값"만 둔다
 * - 여기 두는 것  : 시작 동작, 창 동작, 알림, 음성 사용 여부
 * - 여기 두지 않는 것
 *   - 저장된 할 일/일정        → CalendarEntry (calendar 모듈)
 *   - 일정별 알림 시간         → Notification (여기 값은 "기본값"일 뿐)
 *   - 대화 기억                → ChatMessage (5단계)
 *   - 캐릭터 이름/말투/목소리  → Persona (캐릭터 파일, 실행 중 고정)
 *   - API 키, DB 접속 정보     → 환경변수 (비밀 값은 절대 DB/코드에 두지 않음)
 *
 * Persona 와의 차이
 * - Persona : 캐릭터 파일에서 읽고, 앱 실행 중에는 바뀌지 않는다
 * - Setting : DB에 저장하고, 실행 중에 바뀐다
 *             → 화면(PATCH /api/settings)이나 대화("알림 10분 전으로 바꿔줘", SettingTools)로 변경
 *
 * 구조: 엔티티는 하나, 내부를 주제별로 묶는다 (JPA @Embedded)
 * - 테이블 1개, 행 1개 (사용자 1명)
 * - 주제별 묶음은 값 객체(@Embeddable)로 만들고, 화면의 설정 탭(시작/창/알림/음성)과 1:1로 맞춘다
 * - 항목이 늘어도 엔티티를 쪼개지 않고, 묶음에 필드를 추가하거나 묶음을 하나 더 만든다
 *
 *   Setting
 *   ├─ StartupSettings       startup
 *   │   ├─ boolean autoStart            PC 부팅 시 자동 실행 (기본 true)
 *   │   ├─ boolean briefingOnStartup    시작할 때 오늘의 브리핑 (기본 true)
 *   │   └─ boolean startMinimized       시작 시 창 없이 트레이로만 (기본 true)
 *   ├─ WindowSettings        window
 *   │   └─ boolean closeToTray          창 닫으면 트레이로 / false면 완전 종료 (기본 true)
 *   ├─ NotificationSettings  notification
 *   │   ├─ boolean enabled              알림 사용 (기본 true)
 *   │   ├─ int minutesBefore            알림 기본값: 일정 몇 분 전 (기본 30). 일정별 변경은 Notification
 *   │   └─ LocalTime dateOnlyNotifyTime 날짜만 있는 할 일의 알림 시각 (기본 09:00)
 *   └─ VoiceSettings         voice
 *       └─ boolean enabled              음성으로 말할지 (기본 false). 목소리 종류는 Persona.voice
 *
 * 기본값: 별도 도메인을 만들지 않는다
 * - 기본값은 새로운 개념이 아니라 "Setting 이 처음 만들어질 때의 값"이다
 * - static Setting defaults()  : 위 기본값으로 생성. 기본값은 이 메서드 한 곳에서만 관리
 * - 첫 실행 시 DB에 설정이 없으면 SettingService 가 defaults() 로 1행 저장, 이후 실행은 DB 값 사용
 * - resetToDefaults()          : "기본값으로 되돌리기". defaults() 와 같은 값을 재사용
 * - 다른 사용자가 기본값 자체를 바꿔야 하는 요구가 생기면 그때 yml 로 분리 (지금은 코드가 단순)
 *
 * 검증: 도메인에서 한다
 * - 값 변경은 setter 가 아니라 의미 있는 메서드로만 (예: changeNotifyMinutesBefore(int))
 * - 규칙 예: minutesBefore 는 0 ~ 1440(하루) 분
 * - 화면에서 바꾸든 대화(LLM 도구)로 바꾸든 같은 규칙이 적용된다
 *
 * 부팅 시 자동 실행 / 트레이
 * - 이 클래스에는 "켤지 말지" 값만 둔다
 * - 실제 Windows 시작 프로그램 등록/해제, 트레이 아이콘, 알림창 표시는 infrastructure 에서 처리 (3단계)
 * - autoStart 값이 바뀌면 application 서비스가 infrastructure 를 호출해 실제 등록 상태를 맞춘다
 */
public class Setting {
}
