// 캘린더 REST API 클라이언트. 백엔드 CalendarEntryController 와 1:1 로 대응한다.

/** 서버 응답 (CalendarEntryResponse) */
export interface CalendarEntry {
  id: number
  date: string // yyyy-MM-dd
  time: string | null // HH:mm, 시각 없는 할 일이면 null
  content: string
  done: boolean
}

/** 추가/수정 요청 (CalendarEntryRequest) */
export interface CalendarEntryInput {
  date: string
  time: string | null
  content: string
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
  list: (from: string, to: string) =>
    request<CalendarEntry[]>(`/api/entries?from=${from}&to=${to}`),

  create: (input: CalendarEntryInput) =>
    request<CalendarEntry>('/api/entries', { method: 'POST', body: JSON.stringify(input) }),

  update: (id: number, input: CalendarEntryInput) =>
    request<CalendarEntry>(`/api/entries/${id}`, { method: 'PUT', body: JSON.stringify(input) }),

  setDone: (id: number, done: boolean) =>
    request<CalendarEntry>(`/api/entries/${id}/done`, { method: done ? 'PUT' : 'DELETE' }),

  remove: (id: number) =>
    request<void>(`/api/entries/${id}`, { method: 'DELETE' }),
}
