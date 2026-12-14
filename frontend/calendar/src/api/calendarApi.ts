// 캘린더 REST API 클라이언트. 백엔드 CalendarEntryController(/api/entries), CalendarDayController(/api/days),
// CalendarSettingController(/api/calendar-settings), SpecialDayController(/api/special-days),
// EntryRecurrenceController(/api/entries/{id}/recurrence), RecurrenceController(/api/recurrences), LunarCalendarController(/api/lunar-dates), FontController(/api/fonts) 와 대응한다.

/** 서버 응답 (CalendarEntryResponse) */
export interface CalendarEntry {
  id: number
  date: string // yyyy-MM-dd
  content: string // 적은 그대로. 시각도 여기에 괄호로 들어 있다: '알바 (17:30 - 20:30)'
  time: string | null // HH:mm, content 에서 서버가 읽은 시작 시각 (읽기 전용)
  endTime: string | null // HH:mm, 끝 시각 (읽기 전용)
  position: number // 그날 목록에서의 순서 (1부터)
  done: boolean
  color: string | null // 글자색 '#rrggbb', 기본색이면 null
  recurrenceId: number | null // 반복 항목이면 규칙 id, 아니면 null
}

/** 반복 주기 */
export type RecurrenceFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY' | 'LUNAR_YEARLY'

/** 항목에 걸린 반복 (RecurrenceResponse) */
export interface Recurrence {
  frequency: RecurrenceFrequency
  anchorDate: string // 날짜 계산의 기준일
  until: string | null // 마지막 날짜, 무제한이면 null
}

/** 반복 걸기/바꾸기 요청 (RecurrenceRequest). count 와 until 은 하나만, 둘 다 null 이면 무제한 */
export interface RecurrenceInput {
  content: string
  color: string | null
  frequency: RecurrenceFrequency
  count: number | null // 그날을 포함한 횟수
  until: string | null
}

/** 반복 일정 목록의 한 줄 (RecurrenceSummaryResponse) */
export interface RecurrenceSummary extends Recurrence {
  id: number
  content: string
  color: string | null
  nextEntryId: number // 다음 항목. 수정·삭제는 이 항목부터
  nextDate: string
}

/** 하루 저장 요청의 한 줄 (DayEntryLineRequest). 배열 순서가 곧 줄 순서 */
export interface DayEntryLine {
  id: number | null // 새로 적은 줄이면 null
  content: string
  done: boolean
  color: string | null
}

/** 하루 저장 요청 (DayRequest) */
export interface DayInput {
  backgroundColor: string | null // 날짜 칸 배경색, 지우려면 null
  entries: DayEntryLine[]
}

/** 하루 응답 (DayResponse) */
export interface Day {
  date: string
  backgroundColor: string | null
  entries: CalendarEntry[]
}

/** 꾸민 날짜 (DayStyleResponse). 월간 조회에는 꾸민 날만 온다 */
export interface DayStyle {
  date: string
  backgroundColor: string | null
}

/** 월간 달력 보기 방식. 변동 월 = 앞뒤 달 조금씩, 전체 월 = 그 달만 */
export type CalendarStyle = 'ROLLING_MONTH' | 'FULL_MONTH'

/** 달력 칸의 항목 앞 표시 */
export type EntryMarker = 'NONE' | 'NUMBER' | 'DOT'

/** 하루 목록을 저장했을 때 나는 소리 */
export type EditSound = 'NONE' | 'TICK' | 'POP' | 'BELL'

/** 글자 모양 한 벌 (서버 TextStyle). null 이면 기본 글꼴 / 기본색 */
export interface TextStyle {
  family: string | null
  size: number // px, 8~32
  bold: boolean
  italic: boolean
  color: string | null
}

/** 이 PC 에 설치된 글꼴 (FontResponse) */
export interface InstalledFont {
  name: string
  korean: boolean // 한글을 그릴 수 있는지
}

/** 요일 (java.time.DayOfWeek 이름) */
export type DayOfWeek = 'SUNDAY' | 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY'

/** 단축키. 꺼도 정해 둔 키는 남는다 */
export interface Shortcut {
  enabled: boolean
  keys: string // 'Ctrl+Alt+F'
}

/** 캘린더 설정 (CalendarSettingDto). 설정 창의 묶음 하나 = 필드 하나 */
export interface CalendarSettings {
  layout: {
    style: CalendarStyle
    maxRows: number // 화면에서 안 씀: 스크롤을 없애고 모든 줄을 창에 맞춘다. 서버에는 남아 있어 받은 값을 그대로 돌려준다
    pastWeeks: number // 화면에서 안 씀 (위와 같음)
  }
  display: {
    monthGap: boolean // 달이 바뀌는 곳에서 줄을 끊기 (계단 모양)
    weekNumbers: boolean // 줄 왼쪽에 주 번호
    shadow: boolean
    glass: boolean // 칸 뒤 배경 흐리게
    transparency: number // 칸 배경이 비치는 정도(%), 0~90
  }
  holiday: {
    show: boolean // 대한민국 공휴일 표시
  }
  lunar: {
    showLunar: boolean // 날짜마다 음력
    showSolarTerms: boolean // 24절기 이름
  }
  cellStyle: {
    marker: EntryMarker
    cellGap: number // 날짜 칸 사이 간격(px), 0~10
    lineGap: number // 칸 안의 항목 사이 간격(px), 0~10
  }
  cellDisplay: {
    editorCheckbox: boolean // 편집 팝업의 줄마다 완료 체크박스
    cellCheckbox: boolean // 달력 칸의 항목마다 완료 체크박스
    singleLine: boolean // 긴 내용을 한 줄로 줄이기
    showDone: boolean // 완료한 항목도 달력 칸에 보이기
    doneIcon: boolean // 완료한 항목 앞에 ✓
  }
  cellBehavior: {
    doneToBottom: boolean // 완료한 항목을 아래로 (보이는 순서만)
    sortByTime: boolean // 시각순 (보이는 순서만)
    autoHeight: boolean // 내용이 많은 줄의 칸 높이를 늘리기
  }
  cellSound: {
    editSaved: EditSound
  }
  calendarFont: TextStyle // 날짜, 요일, 제목
  entryFont: TextStyle // 칸 안의 항목
  colors: {
    // 모두 '#rrggbb', 기본색이면 null
    calendarBackground: string | null
    restDayBackground: string | null // 쉬는 요일(restDays)과 공휴일 칸
    todayBorder: string | null
    headerButton: string | null
    holidayText: string | null
    solarTermText: string | null
  }
  week: {
    startDay: DayOfWeek // 달력 한 줄의 첫 요일
    firstWeek: number // 그 해의 몇 번째 주를 1주로 셀지, 1~53
  }
  restDays: {
    show: boolean // 쉬는 요일을 색으로 구분할지
    days: DayOfWeek[]
  }
  shortcuts: {
    toggleDone: Shortcut // 완료한 항목 보이기/숨기기
    saveEdit: Shortcut // 편집 창 저장하고 닫기
  }
}

/** 특일 (SpecialDayResponse): 공휴일 또는 24절기 */
export interface SpecialDay {
  date: string // 'yyyy-MM-dd'
  name: string
  kind: 'HOLIDAY' | 'SOLAR_TERM'
}

/** 음력 (LunarDateResponse) */
export interface LunarDate {
  date: string // 양력 'yyyy-MM-dd'
  year: number
  month: number
  day: number
  leapMonth: boolean
  label: string // "10.23", 윤달이면 "윤6.1"
}

/** 서버 오류 (RFC 9457 Problem Details) 를 담는 예외 */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let res: Response
  try {
    res = await fetch(path, {
      ...init,
      headers: init?.body ? { 'Content-Type': 'application/json' } : undefined,
    })
  } catch {
    throw new ApiError(0, '서버에 연결할 수 없어요. 캘린더 서버가 실행 중인지 확인해 주세요.')
  }

  if (!res.ok) {
    // 서버는 오류를 { title, status, detail } 형식으로 돌려준다
    const problem = await res.json().catch(() => null)
    throw new ApiError(res.status, problem?.detail ?? `요청 실패 (${res.status})`)
  }
  return res.status === 204 ? (undefined as T) : res.json()
}

/** 화면에 보일 오류 문장 */
export function errorMessage(e: unknown): string {
  if (e instanceof ApiError) return e.message
  return '알 수 없는 오류가 발생했어요.'
}

export const calendarApi = {
  /** 기간 조회 (월간 달력 한 화면) */
  list: (from: string, to: string) =>
    request<CalendarEntry[]>(`/api/entries?from=${from}&to=${to}`),

  /** 기간의 꾸민 날짜들 (배경색) */
  listDayStyles: (from: string, to: string) =>
    request<DayStyle[]>(`/api/days?from=${from}&to=${to}`),

  /**
   * 하루(배경색 + 목록)를 통째로 저장한다. 서버가 한 트랜잭션으로 추가/수정/삭제/순서/색을 처리하고
   * 저장 후 하루(새 줄은 id 가 채워진)를 돌려준다.
   */
  saveDay: (date: string, input: DayInput) =>
    request<Day>(`/api/days/${date}`, { method: 'PUT', body: JSON.stringify(input) }),

  /** 항목 하나의 완료 켜기/끄기 → 바뀐 항목 */
  setDone: (id: number, done: boolean) =>
    request<CalendarEntry>(`/api/entries/${id}/done`, { method: done ? 'PUT' : 'DELETE' }),

  /** 항목에 걸린 반복 */
  getRecurrence: (id: number) => request<Recurrence>(`/api/entries/${id}/recurrence`),

  /** 반복 걸기. 이미 반복 항목이면 그날부터 이후를 모두 바꾼다 */
  repeat: (id: number, input: RecurrenceInput) =>
    request<CalendarEntry>(`/api/entries/${id}/recurrence`, { method: 'PUT', body: JSON.stringify(input) }),

  /** 그날부터 이후의 반복 항목을 모두 지운다 */
  stopRepeat: (id: number) => request<void>(`/api/entries/${id}/recurrence`, { method: 'DELETE' }),

  /** 앞으로 남은 일정이 있는 반복 전체 (다음 날짜 순) */
  listRecurrences: () => request<RecurrenceSummary[]>('/api/recurrences'),

  /** 시작 날짜를 정해 반복 일정 새로 만들기 → 첫 항목 */
  createRecurrence: (input: RecurrenceInput & { startDate: string }) =>
    request<CalendarEntry>('/api/recurrences', { method: 'POST', body: JSON.stringify(input) }),

  /** 기간의 공휴일·절기. 서버가 출처 API 를 못 쓰면 빈 목록 */
  listSpecialDays: (from: string, to: string) => request<SpecialDay[]>(`/api/special-days?from=${from}&to=${to}`),

  /** 기간의 날짜별 음력 */
  listLunarDates: (from: string, to: string) => request<LunarDate[]>(`/api/lunar-dates?from=${from}&to=${to}`),

  /** 이 PC 에 설치된 글꼴 (한글 글꼴 먼저) */
  listFonts: () => request<InstalledFont[]>('/api/fonts'),

  /** 캘린더 설정 (저장된 게 없으면 서버 기본값) */
  getSettings: () => request<CalendarSettings>('/api/calendar-settings'),

  saveSettings: (settings: CalendarSettings) =>
    request<CalendarSettings>('/api/calendar-settings', { method: 'PUT', body: JSON.stringify(settings) }),

  /** 기본값으로 되돌리기 → 기본값 */
  resetSettings: () => request<CalendarSettings>('/api/calendar-settings', { method: 'DELETE' }),
}
