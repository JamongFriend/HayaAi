// 날짜 계산 도우미. 외부 라이브러리 없이 브라우저 기본 Date 를 "로컬 시간" 기준으로만 쓴다.

/** Date → 'yyyy-MM-dd' (서버 API 형식) */
export function toIsoDate(d: Date): string {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

export function addDays(d: Date, days: number): Date {
  return new Date(d.getFullYear(), d.getMonth(), d.getDate() + days)
}

export function addMonths(d: Date, months: number): Date {
  return new Date(d.getFullYear(), d.getMonth() + months, 1)
}

/** 해당 월의 1일 */
export function startOfMonth(d: Date): Date {
  return new Date(d.getFullYear(), d.getMonth(), 1)
}

/**
 * 월간 달력에 표시할 42일(6주). 일요일부터 시작한다.
 * 앞뒤 달의 날짜도 채워서 항상 같은 크기의 격자를 만든다.
 */
export function monthGrid(month: Date): Date[] {
  const first = startOfMonth(month)
  const gridStart = addDays(first, -first.getDay()) // 그 주의 일요일
  return Array.from({ length: 42 }, (_, i) => addDays(gridStart, i))
}

export const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']

/**
 * 입력 한 줄을 시각과 내용으로 나눈다.
 *   '15:00 팀 회의' → { time: '15:00', content: '팀 회의' }
 *   '9:30 병원'     → { time: '09:30', content: '병원' }
 *   '이력서 수정'   → { time: null,    content: '이력서 수정' }
 */
export function parseEntryText(text: string): { time: string | null; content: string } {
  const match = text.trim().match(/^([01]?\d|2[0-3]):([0-5]\d)\s+(.+)$/)
  if (!match) {
    return { time: null, content: text.trim() }
  }
  return { time: `${match[1].padStart(2, '0')}:${match[2]}`, content: match[3].trim() }
}

/** parseEntryText 의 반대: 수정할 때 입력창에 다시 채워 넣는 문자열 */
export function formatEntryText(time: string | null, content: string): string {
  return time ? `${time} ${content}` : content
}
