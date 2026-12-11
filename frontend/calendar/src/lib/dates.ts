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

/** 'yyyy-MM-dd' → '2026년 12월 16일' (팝업 머리글) */
export function formatKoreanDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return `${y}년 ${m}월 ${d}일`
}
