package io.github.JamongFriend.HayaAi.assistant.domain;

/**
 * [알림] 캘린더 항목을 "언제, 어떻게 알려줬는가"를 기록한다. (로드맵 3단계)
 *
 * 위치: calendar 모듈로 옮길 예정. 캘린더만 쓰는 사람도 알림이 필요하므로 캘린더의 기능으로 본다.
 *       아이는 같은 알림을 자기 목소리/말투로 전달하는 역할만 맡는다.
 *
 * CalendarEntry(구 Todo) 와의 역할 구분
 * - CalendarEntry : 무엇을, 언제 하나 (항목 자체: 날짜 + 선택 시각)
 * - Notification : 언제 알려야 하고, 알려줬는지 (알림 예약 + 전달 상태)
 * - 하나의 항목에 알림이 여러 개 붙을 수 있다 (예: 하루 전, 30분 전, "다시 알려줘" 요청)
 *
 * 핵심 시나리오: PC가 꺼져 있는 동안 지나간 알림 처리
 * - 부팅 시 "알릴 시각이 지났는데 아직 PENDING" 인 알림을 찾아 "놓친 일정이 있어요"라고 알린다
 * - 알린 뒤 상태를 MISSED 로 바꿔서, 부팅할 때마다 같은 알림이 반복되지 않게 한다
 *
 * 계층 분리
 * - 이 클래스는 "무엇을 알릴지"까지만 안다
 * - Windows 데스크톱 알림을 실제로 띄우는 코드는 infrastructure 에 둔다
 * - 마감 임박 체크(@Scheduled)와 부팅 시 놓친 알림 조회는 application 서비스가 담당
 *
 * 개별 알림 시간 (결정됨)
 * - 알림 시간은 CalendarEntry 가 아니라 여기서 관리한다 (항목 하나에 알림 여러 개, 알림마다 상태가 필요하므로)
 * - Setting.notification.minutesBefore (NotificationSettings) 는 "기본값". 할 일을 추가하면 기본값으로 알림 1개를 자동 생성
 * - "A 일정은 2시간 전에 알려줘"   → 그 일정의 알림을 120분 전으로 변경 (도구: setReminder)
 * - "2시간 전에도 알려줘"          → 알림 추가 (도구: addReminder)
 * - 시각 없이 날짜만 있는 할 일    → 그날 오전 9시에 알림 (기준 시각은 Setting.notification.dateOnlyNotifyTime)
 * - 일정 시각이 바뀌면 offsetMinutes 가 있는 대기 중 알림은 notifyAt 을 다시 계산한다
 *
 * 예정 필드 (구현 시 @Entity 로 전환)
 * - Long id
 * - Long entryId             대상 캘린더 항목
 * - Integer offsetMinutes    일정보다 몇 분 전인지 (예: 120). "내일 9시에 알려줘" 같은 고정 시각이면 null
 * - LocalDateTime notifyAt   실제로 알릴 시각 (조회용: 지났는데 PENDING 인 알림 찾기)
 * - NotificationStatus status : PENDING(대기) / SENT(전송됨) / MISSED(놓침)
 * - LocalDateTime sentAt     실제로 알린 시각
 *
 * 예정 동작
 * - markSent(now) / markMissed(now) : 상태 변경은 이 클래스의 메서드로만 (규칙을 도메인에 둔다)
 * - isOverdue(now)                  : 알릴 시각이 지났는데 아직 대기 중인지
 */
public class Notification {
}
