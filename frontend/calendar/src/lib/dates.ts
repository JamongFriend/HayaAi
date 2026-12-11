// 날짜 계산 도우미. 외부 라이브러리 없이 브라우저 기본 Date 를 "로컬 시간" 기준으로만 쓴다.

import type { CalendarStyle } from '../api/calendarApi'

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
 * 보기 방식(설정 > 캘린더 > 스타일)
 * - 변동 월(ROLLING_MONTH): 아래처럼 지난달 마지막 주와 다음 달 첫 주를 앞뒤에 한 줄씩 붙인다
 * - 전체 월(FULL_MONTH): 그 달 줄만 (1일 ~ 말일)
 *
 * 월 간격(monthGap)을 끄면 변동 월에서 달 경계로 줄을 끊지 않는다: 그 달이 걸친 주들을 앞뒤 달 날짜까지 꽉 채워 보여 준다.
 * (전체 월은 앞뒤 달이 없어서 차이가 없다)
 *
 *   [지난달 마지막 주]  29 30 ·  ·  ·  ·  ·     ← 지난달 날짜만
 *   [이번 달 첫 주]     ·  ·  1  2  3  4  5     ← 1일부터 새 줄에서 시작
 *   ...
 *   [이번 달 마지막 주] 27 28 29 30 31 ·  ·
 *   [다음 달 첫 주]     ·  ·  ·  ·  ·  1  2     ← 다음 달 날짜만
 *
 * 같은 주라도 달이 다르면 다른 줄에 놓는다 → 1일 바로 위 칸은 항상 비어 있어서 "12월" 탭을 붙일 자리가 된다.
 * 줄 수는 달마다 다르다: 이번 달 4~6줄 (+ 변동 월이면 앞뒤 1줄씩).
 */
export function monthRows(month: Date, style: CalendarStyle = 'ROLLING_MONTH', monthGap = true): WeekRow[] {
  const first = startOfMonth(month)
  const last = new Date(first.getFullYear(), first.getMonth() + 1, 0)
  const prevLast = addDays(first, -1)
  const nextFirst = addDays(last, 1)

  if (style === 'FULL_MONTH') {
    return weeksBetween(first, last)
  }
  if (!monthGap) {
    return weeksBetween(first, last).map((row) => weekOf(row.find((d) => d !== null)!, () => true))
  }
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

/**
 * 줄(일~토)의 주 번호. ISO 8601 주 번호(월요일 시작, 그 해의 첫 목요일이 든 주가 1주)를 그 줄의 월요일로 계산한다.
 * 일요일 시작 달력과 월요일 시작 주 번호가 하루 어긋나지만, 줄 하나에 번호 하나가 붙어 보기 쉽다.
 */
export function weekNumber(row: WeekRow): number {
  const any = row.find((d) => d !== null)!
  const monday = addDays(any, 1 - any.getDay())
  const thursday = addDays(monday, 3) // 이 목요일이 속한 해가 주의 해
  const jan1 = new Date(thursday.getFullYear(), 0, 1)
  const dayOfYear = Math.round((thursday.getTime() - jan1.getTime()) / 86_400_000)
  return Math.floor(dayOfYear / 7) + 1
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
