/**
 * 캘린더 모듈: 일정(Event) 도메인, 서비스, API, 캘린더 화면. (다음 단계에서 구현)
 *
 * 규칙
 * - assistant 모듈을 절대 참조하지 않는다 (캘린더 전용 앱으로 단독 배포 가능해야 함)
 *   calendar/build.gradle 에 assistant 의존성이 없으므로 import 하면 컴파일 에러가 난다
 * - 다른 모듈에 알려야 할 일(예: 일정 생성)은 스프링 이벤트로 발행만 하고, 누가 듣는지는 모른다
 *   예: EventCreated 발행 → assistant 가 듣고 알림 생성
 *
 * 패키지 구조는 assistant 와 같은 레이어 방식을 따른다
 * (presentation / application / domain / infrastructure / config)
 */
package io.github.JamongFriend.HayaAi.calendar;
