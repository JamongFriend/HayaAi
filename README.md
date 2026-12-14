# HayaAi

직접 만든 캘린더에 일정과 할 일을 적어 두면, PC를 켤 때 브리핑하고 대화로 조회·추가·완료해 주는 개인 AI 비서 **하야사카 아이(Hayasaka Ai)**.

LLM이 DB를 직접 다루지 않고 **백엔드가 정의한 도구(@Tool)만 호출**하게 설계해서,
LLM 연동을 백엔드 관점에서 통제할 수 있게 만드는 것이 목표입니다.

## 주요 기능
- **캘린더**: 날짜 칸에 할 일과 일정을 적는 달력. 날짜는 필수, 시각은 선택입니다. (화면은 개발 중)
- **시작 브리핑**: 앱이 실행되면 오늘의 일정과 할 일, 지난 날짜에 못 끝낸 항목을 정리해서 알려줍니다.
- **자연어로 캘린더 관리**: "내일 3시에 팀 회의 추가해줘"처럼 말하면 캘린더 항목을 조회·추가·완료합니다. 캘린더 화면과 같은 데이터입니다.
- **날짜 해석**: "내일", "이번 주" 같은 표현을 `today` 도구로 실제 날짜로 바꿔서 저장합니다.

## 기술 스택
| 구분 | 사용 기술 |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.2, Spring Data JPA |
| AI | Spring AI 2.1 (`ChatClient`, tool calling), Google Gemini (`gemini-2.5-flash`) |
| DB | MySQL 8 |
| Frontend | React 19, TypeScript, Vite (캘린더 화면) |
| Build | Gradle 9 (React 빌드까지 포함), Node.js 26 LTS |

## 동작 흐름
```mermaid
sequenceDiagram
    participant U as 사용자 (콘솔)
    participant C as ConsoleChatRunner
    participant S as AssistantService
    participant L as Gemini (LLM)
    participant T as CalendarTools → CalendarEntryService
    participant D as MySQL

    U->>C: "내일까지 이력서 수정하기 추가해줘"
    C->>S: ask(message)
    S->>L: 시스템 프롬프트 + 메시지 + 도구 목록
    L-->>S: today() 호출 요청
    S->>T: today()
    T-->>S: "2026-12-09"
    L-->>S: addEntry("이력서 수정하기", "2026-12-10") 호출 요청
    S->>T: addEntry(...)
    T->>D: INSERT
    T-->>S: "추가됨: #1 이력서 수정하기 (마감: 2026-12-10)"
    S->>L: 도구 실행 결과 전달
    L-->>S: 최종 답변
    S-->>C: 답변 텍스트
    C-->>U: "아이> 내일(12/10) 마감으로 추가했어요."
```
도구 호출 요청과 결과 전달은 Spring AI가 처리합니다. 애플리케이션 코드는 어떤 도구를 쓸 수 있는지만 등록합니다.

## 프로젝트 구조
Gradle 멀티 모듈입니다. 기능 모듈을 조합해서 실행 앱을 만듭니다.
```
HayaAi
├─ calendar/     캘린더 모듈 (할 일·일정 항목). assistant 를 참조하지 않아 단독 앱으로도 배포 가능
├─ assistant/    아이 모듈 (LLM 대화, 캘린더 도구, 캐릭터)
├─ app-hayaai/     실행 앱 = assistant + calendar. LLM 공급자, DB 드라이버, application.yml 결정
├─ app-calendar/ 캘린더 전용 실행 앱 = calendar + 캘린더 화면 (아이 코드·Spring AI 미포함)
└─ frontend/
   └─ calendar/  캘린더 화면 (React)
```
- 백엔드와 프론트엔드는 **코드는 분리**(`calendar/` vs `frontend/calendar/`)하고, **배포는 실행 앱에서 하나로 합칩니다**(설치 파일 하나로 받는 PC 앱이므로).
- 기능 모듈(`calendar`)은 화면을 갖지 않고 API만 제공합니다. 어떤 화면을 묶을지는 실행 앱이 정합니다 (하야아이는 나중에 캘린더 + 대화 화면을 따로 가짐).
- 의존 방향: `app-hayaai → assistant → calendar` (calendar 는 아무것도 모름)
- `app-calendar`의 빌드 결과물에는 아이 코드와 Spring AI가 들어가지 않습니다.

### assistant 모듈
```
assistant/src/main/java/io/github/JamongFriend/HayaAi/assistant
├─ presentation/                입구 (사용자·LLM의 요청을 받는 곳)
│  ├─ ConsoleChatRunner.java    터미널 대화 루프 (시작 시 브리핑 → 입력 대기)
│  └─ CalendarTools.java        LLM이 호출하는 캘린더 도구 (@Tool): now, listEntriesOn, listEntriesBetween, listPendingEntries, addEntry, completeEntry
├─ application/                 서비스 (유스케이스, 트랜잭션)
│  ├─ AssistantService.java     ChatClient로 LLM 호출, 시스템 프롬프트, 시작 브리핑
│  └─ AssistantTool.java        도구 클래스 표시용 인터페이스 (구현하면 자동 등록)
├─ domain/
│  └─ Persona.java              비서 캐릭터의 틀 (이름, 역할, 성격, 말투, 호칭, 예시 대사)
└─ config/
   └─ PersonaConfig.java        캐릭터 파일 → Persona 빈 생성

assistant/src/main/resources/personas/hayasaka-ai.yml   기본 캐릭터 (하야사카 아이)
app-hayaai/src/main/resources/application.yml             실행 설정 (DB, LLM, 캐릭터 선택)
```
레이어 의존 방향: `presentation → application → domain ← infrastructure`

### calendar 모듈
```
calendar/src/main/java/io/github/JamongFriend/HayaAi/calendar
├─ presentation/controller/                 REST API (아래 표)
├─ presentation/controller/CalendarApiExceptionHandler 오류 응답을 RFC 9457 Problem Details 로 통일
├─ presentation/dto/                        요청·응답 DTO (엔티티를 API로 직접 노출하지 않음)
├─ application/CalendarEntryService.java    조회(날짜·기간·미완료), 추가, 완료/취소, 수정, 삭제
├─ domain/entry/                            캘린더 항목 엔티티, 내용에서 시각 읽기
├─ domain/{day,recurrence,setting,specialday,lunar}/   날짜 꾸밈, 반복 규칙, 캘린더 설정, 공휴일·절기, 음력
├─ domain/common/                           여러 기능이 함께 쓰는 값 규칙 (색 값)
└─ infrastructure/CalendarEntryRepository   JPA 리포지토리 (날짜 → 시각 → 등록 순 정렬)

frontend/calendar/                          캘린더 화면 (React + TypeScript + Vite)
├─ src/api/calendarApi.ts                   REST API 클라이언트 (서버 오류 Problem Details 처리)
├─ src/hooks/useCalendarEntries.ts          한 달 화면 데이터 로드·추가·수정·완료·삭제
├─ src/components/                          DayCell(날짜 칸), EntryItem(항목 한 줄), InlineInput(한 줄 입력)
└─ src/lib/dates.ts                         월간 격자 계산, "15:00 회의" 입력 해석
```
`app-calendar`를 빌드하면 Gradle 이 React 를 빌드해서 앱 jar 의 `static/`에 넣기 때문에, Spring Boot 가 API와 화면을 같은 주소에서 함께 제공합니다.
캘린더 화면(REST API)과 아이(LLM 도구)가 같은 `CalendarEntryService`를 씁니다.

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/api/entries?from=2026-12-01&to=2026-12-31` | 기간 조회 (최대 366일) |
| POST | `/api/entries` | 추가 → 201 + Location |
| PUT | `/api/entries/{id}` | 날짜·시각·내용 수정 |
| PUT / DELETE | `/api/entries/{id}/done` | 완료 체크 / 해제 (멱등) |
| DELETE | `/api/entries/{id}` | 삭제 → 204 |
| GET / PUT / DELETE | `/api/entries/{id}/recurrence` | 반복 조회 / 걸기·이후 모두 수정 / 이후 모두 삭제 |
| GET / POST | `/api/recurrences` | 남은 반복 일정 전체 / 시작 날짜를 정해 새로 만들기 |

요청 예: `{"date": "2026-12-10", "time": "15:00", "content": "팀 회의"}` (시각 없는 할 일은 `time` 생략)

API 서버는 `127.0.0.1`에만 열려 있어 같은 네트워크의 다른 기기에서 접근할 수 없습니다.

## 설계 포인트

### 1. LLM 공급자 추상화
비즈니스 코드는 Spring AI의 `ChatClient`에만 의존하고, 특정 공급자의 SDK는 쓰지 않습니다. 모듈 수준에서도 assistant 모듈은 공급자 중립 API(`spring-ai-client-chat`)만 의존하고, 어떤 공급자를 쓸지는 실행 앱이 정합니다.
`app-hayaai/build.gradle`의 모델 starter와 API 키만 바꾸면 Gemini ↔ Claude ↔ Ollama(로컬)로 교체할 수 있고, `AssistantService`는 고칠 필요가 없습니다.

### 2. 도구 기반 데이터 접근
LLM이 SQL을 만들거나 DB에 직접 접근하지 않습니다. `CalendarTools`에 공개한 메서드만 호출할 수 있어서, 데이터를 다루는 범위와 검증은 백엔드가 책임집니다. `CalendarTools`는 입력 검증만 하고 실제 로직은 `CalendarEntryService`에 맡겨서, 나중에 REST API 같은 다른 입구가 생겨도 같은 서비스를 재사용합니다.
새 도구는 `AssistantTool`을 구현한 `XxxTools` 클래스만 추가하면 `AssistantService` 수정 없이 자동으로 등록됩니다.

### 3. 장애 격리
- LLM 호출이 실패해도(키 오류, 네트워크, 타임아웃) 앱은 종료되지 않습니다. 사용자에게 오류를 안내하고, 원인은 로그로 남깁니다.
- 도구 입력이 잘못되면(예: 날짜 형식 오류) 예외 대신 오류 메시지를 LLM에게 돌려줍니다. LLM이 형식을 고쳐서 다시 호출할 수 있습니다.

### 4. 캐릭터는 데이터로, 규칙은 코드로
시스템 프롬프트를 **캐릭터(`Persona`)**와 **운영 규칙(`RULES`)**으로 나눴습니다.
캐릭터끼리 다른 것은 동작이 아니라 값(이름·성격·말투)이므로, 상속 대신 `Persona` 틀 하나에 캐릭터 파일의 값을 채워 객체를 만듭니다. 코드 수정 없이 캐릭터를 바꿀 수 있고, 도구 사용 같은 규칙은 코드에 고정해서 말투를 바꾸다 기능이 깨지지 않게 했습니다. 비어 있는 항목은 프롬프트에 넣지 않아 토큰을 아낍니다.

### 5. 설정과 비밀 값 분리
API 키와 DB 계정은 환경변수로만 주입하고, 코드와 저장소에는 남기지 않습니다.

### 6. 테스트 격리
테스트에서는 `haya.console.enabled=false`로 콘솔 대화를 끕니다. 빌드할 때 실제 LLM이 호출되거나(토큰 비용) 입력을 기다리며 멈추지 않습니다.

## 실행 방법

### 1. 준비
- JDK 25
- Node.js 26 LTS (캘린더 화면 빌드)
- MySQL 8 서버 실행 (DB `hayaai`는 첫 실행 시 자동 생성, 테이블은 JPA가 생성)
- Gemini API 키: https://aistudio.google.com 에서 발급

### 2. 환경변수 설정 (PowerShell)
```powershell
setx GEMINI_API_KEY "발급받은키"
setx DB_USERNAME "root"
setx DB_PASSWORD "MySQL비밀번호"
```
`setx`로 설정한 값은 **새로 연 터미널이나 IDE**부터 적용됩니다. IntelliJ에서는 Run Configuration의 Environment variables에 넣어도 됩니다.

| 변수 | 기본값 | 설명 |
|---|---|---|
| `GEMINI_API_KEY` | (필수) | Gemini API 키 |
| `GEMINI_MODEL` | `gemini-2.5-flash` | 사용할 Gemini 모델 |
| `DB_USERNAME` | `root` | MySQL 사용자 |
| `DB_PASSWORD` | (빈 값) | MySQL 비밀번호 |
| `DB_HOST` / `DB_PORT` | `localhost` / `3306` | MySQL 주소 |
| `DB_NAME` | `hayaai` | 사용할 DB 이름 |
| `HAYA_PERSONA` | `hayasaka-ai` | 사용할 캐릭터 파일 이름 (`personas/<이름>.yml`) |

### 3. 실행
```powershell
.\gradlew.bat :app-hayaai:bootRun --console=plain
```
또는 IntelliJ에서 `app-hayaai` 모듈의 `HayaAiApplication`을 실행합니다. `exit`를 입력하면 종료됩니다.

### 대화 예시
```
=== 오늘의 브리핑 ===
(오늘의 일정·할 일, 못 끝낸 항목 요약)

나> 내일까지 이력서 수정하기 추가해줘
나> 내일 3시에 팀 회의 추가해줘
나> 이번 주 일정 알려줘
나> 할 일 뭐 남았어?
나> 1번 끝냈어
```

### 캘린더만 실행
```powershell
.\gradlew.bat :app-calendar:bootRun
```
브라우저에서 `http://127.0.0.1:8080/` 을 엽니다. 날짜 칸을 더블클릭해서 적고(앞에 `15:00`을 쓰면 시각 일정), 체크로 완료, 항목 더블클릭으로 수정합니다.

화면 개발 중에는 서버를 띄운 상태에서 화면만 따로 실행하면 저장할 때마다 바로 반영됩니다.
```powershell
cd frontend\calendar
npm run dev      # http://localhost:5173 (/api 는 8080 으로 전달)
```
백엔드만 빠르게 빌드하려면 `.\gradlew.bat build -PskipWeb` (Node.js 불필요). 포트는 `CALENDAR_PORT`로 바꿀 수 있고, DB는 하야아이와 같은 `hayaai`를 기본으로 씁니다.

### 캘린더를 데스크톱 창으로 실행
```powershell
.\gradlew.bat :app-calendar:desktopRun
```
[Rust](https://rustup.rs)와 Visual Studio C++ 빌드 도구가 필요합니다. 창(`desktop/calendar`, Tauri)이 서버를 함께 켜고, 옵션 메뉴나 트레이 아이콘의 "종료"를 누르면 서버도 끝납니다. 창은 투명하고 늘 다른 창 뒤에 있으며, 머리글의 이동 버튼을 끌어서 옮기고, 크기는 옵션 메뉴의 "창 위치·크기"에서 바꿉니다. PC를 켤 때 자동으로 띄우려면 설정 → 고급 → "Windows 시작 시 실행"을 켭니다.

### 다른 캐릭터로 바꾸기
1. `assistant/src/main/resources/personas/hayasaka-ai.yml`을 복사해서 같은 폴더에 `my-character.yml`을 만듭니다.
2. 이름, 역할, 성격, 말투, 호칭, 예시 대사를 원하는 대로 바꿉니다. `name`과 `role`은 필수입니다.
3. 환경변수 `HAYA_PERSONA=my-character`를 설정하고 실행합니다.

자바 코드는 수정할 필요가 없습니다.

### 테스트
```powershell
.\gradlew.bat test
```
모듈 단위 테스트(`assistant`)는 DB와 LLM 없이 실행됩니다. `app-hayaai`의 `contextLoads`는 스프링 컨텍스트 전체를 띄우기 때문에 **MySQL이 실행 중이어야** 통과합니다.
```powershell
.\gradlew.bat :assistant:test :calendar:test   # DB 없이 실행 가능
```

## 로드맵
- [ ] 1단계: 터미널에서 LLM과 대화 (코드 작성 완료, 실행 확인 전)
- [ ] 2단계: tool calling으로 캘린더 항목 조회·추가·완료 (코드 작성 완료, 실행 확인 전)
- [ ] 캘린더 1단계: 항목 도메인·서비스, REST API, 월간 달력 화면 (코드 완료, 실행 확인 전)
- [ ] 3단계: Windows 부팅 시 자동 실행 + 데스크톱 알림, `@Scheduled`로 마감 임박 체크
- [ ] 4단계: 도구 확장 (날씨 API, Google Calendar 연동)
- [ ] 5단계: 대화 기억(Spring AI Chat Memory), 음성(STT/TTS)
- [ ] 운영: 응답 지연·재시도, 토큰 사용량 로깅
- [ ] 테스트: Testcontainers로 DB 의존 테스트, 도구 단위 테스트
