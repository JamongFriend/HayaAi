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

/** 한 줄(한 주) = 일~토 7칸. 그 달 블록에 속하지 않는 칸은 null (빈칸, 배경이 비친다) */
export type WeekRow = (Date | null)[]

/**
 * 월간 달력의 줄 배치. 달마다 블록이 끊기는 "계단" 모양이다.
 *
 *   [지난달 마지막 주]  29 30 ·  ·  ·  ·  ·     ← 지난달 날짜만
 *   [이번 달 첫 주]     ·  ·  1  2  3  4  5     ← 1일부터 새 줄에서 시작
 *   ...
 *   [이번 달 마지막 주] 27 28 29 30 31 ·  ·
 *   [다음 달 첫 주]     ·  ·  ·  ·  ·  1  2     ← 다음 달 날짜만
 *
 * 같은 주라도 달이 다르면 다른 줄에 놓는다 → 1일 바로 위 칸은 항상 비어 있어서 "12월" 탭을 붙일 자리가 된다.
 * 줄 수는 달마다 6~8줄 (이번 달 4~6줄 + 앞뒤 1줄씩).
 */
export function monthRows(month: Date): WeekRow[] {
  const first = startOfMonth(month)
  const last = new Date(first.getFullYear(), first.getMonth() + 1, 0)
  const prevLast = addDays(first, -1)
  const nextFirst = addDays(last, 1)

  return [
    weekOf(prevLast, (d) => d.getMonth() === prevLast.getMonth()),
    ...weeksBetween(first, last),
    weekOf(nextFirst, (d) => d.getMonth() === nextFirst.getMonth()),
  ]
}

/** 날짜가 든 주(일~토)에서 조건에 맞는 날만 남긴다 */
function weekOf(day: Date, keep: (d: Date) => boolean): WeekRow {
  const sunday = addDays(day, -day.getDay())
  return Array.from({ length: 7 }, (_, i) => {
    const d = addDays(sunday, i)
    return keep(d) ? d : null
  })
}

/** first ~ last 를 주 단위 줄로. 범위 밖 칸은 null */
function weeksBetween(first: Date, last: Date): WeekRow[] {
  const rows: WeekRow[] = []
  for (let sunday = addDays(first, -first.getDay()); sunday <= last; sunday = addDays(sunday, 7)) {
    rows.push(weekOf(sunday, (d) => d >= first && d <= last))
  }
  return rows
}

export const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']

/** 요일 머리줄용 전체 이름 */
export const WEEKDAY_NAMES = WEEKDAYS.map((w) => `${w}요일`)

/** 'yyyy-MM-dd' → '2026년 12월 16일' (팝업 머리글) */
export function formatKoreanDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return `${y}년 ${m}월 ${d}일`
}

/** Date → '2026년 12월 11일 금요일' (머리글) */
export function formatFullDate(d: Date): string {
  return `${d.getFullYear()}년 ${d.getMonth() + 1}월 ${d.getDate()}일 ${WEEKDAYS[d.getDay()]}요일`
}
