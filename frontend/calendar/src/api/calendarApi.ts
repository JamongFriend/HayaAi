// 캘린더 REST API 클라이언트. 백엔드 CalendarEntryController(/api/entries) / CalendarDayController(/api/days) 와 대응한다.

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
}
