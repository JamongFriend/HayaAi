// 날짜 계산 도우미. 외부 라이브러리 없이 브라우저 기본 Date 를 "로컬 시간" 기준으로만 쓴다.

import type { CalendarSettings, CalendarStyle, DayOfWeek } from '../api/calendarApi'

/** 요일 이름. 순서가 Date.getDay() 와 같다 (일요일 = 0) */
export const DAYS_OF_WEEK: DayOfWeek[] = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY']

/** Date → 'yyyy-MM-dd' (서버 API 형식) */
export function toIsoDate(d: Date): string {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

/** 'yyyy-MM-dd' → 그날 0시 (이 PC 시간대). new Date(iso) 는 UTC 0시로 읽어서 쓰지 않는다 */
export function parseIsoDate(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d)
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

/** 날짜가 든 줄(주)의 첫 날. 시작 요일은 설정 > 고급에서 고른다 */
export function startOfWeek(d: Date, startDay: DayOfWeek): Date {
  return addDays(d, -daysAfter(startDay, d.getDay()))
}

/** 시작 요일에서 며칠 뒤에 그 요일(0~6)이 오는지, 0~6 */
function daysAfter(startDay: DayOfWeek, day: number): number {
  return (day - DAYS_OF_WEEK.indexOf(startDay) + 7) % 7
}

/** 한 줄(한 주) = 시작 요일부터 7칸. 그 달 블록에 속하지 않는 칸은 null (빈칸, 배경이 비친다) */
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
export function monthRows(month: Date, style: CalendarStyle, monthGap: boolean, startDay: DayOfWeek): WeekRow[] {
  const first = startOfMonth(month)
  const last = new Date(first.getFullYear(), first.getMonth() + 1, 0)
  const prevLast = addDays(first, -1)
  const nextFirst = addDays(last, 1)

  if (style === 'FULL_MONTH') {
    return weeksBetween(first, last, startDay)
  }
  if (!monthGap) {
    return weeksBetween(first, last, startDay).map((row) => weekOf(row.find((d) => d !== null)!, startDay, () => true))
  }
  return [
    weekOf(prevLast, startDay, (d) => d.getMonth() === prevLast.getMonth()),
    ...weeksBetween(first, last, startDay),
    weekOf(nextFirst, startDay, (d) => d.getMonth() === nextFirst.getMonth()),
  ]
}

/**
 * 변동 월로 이번 달을 볼 때의 줄: 달에 맞추지 않고 오늘에 맞춘다.
 * 오늘이 있는 주보다 pastWeeks 주 앞에서 시작해 maxRows 줄 (설정 > 캘린더 > 지나간 주 표시, 최대 행).
 * → 월말에도 앞으로의 일정이 늘 같은 만큼 보인다.
 *
 * weeksBack: 마우스 휠로 거슬러 올라간 주 수 (0 ~ maxWeeksBack)
 */
export function rowsAroundToday(
  today: Date,
  { maxRows, pastWeeks }: CalendarSettings['layout'],
  monthGap: boolean,
  startDay: DayOfWeek,
  weeksBack: number,
): WeekRow[] {
  const start = addDays(startOfWeek(today, startDay), -7 * (pastWeeks + weeksBack))
  const rows: WeekRow[] = []
  for (let week = start; rows.length < maxRows + pastWeeks + 1; week = addDays(week, 7)) {
    const weekEnd = addDays(week, 6)
    if (monthGap && week.getMonth() !== weekEnd.getMonth()) {
      // 달이 바뀌는 주는 두 줄로 나눈다 (monthRows 와 같은 계단 모양)
      rows.push(weekOf(week, startDay, (d) => d.getMonth() === week.getMonth()))
      rows.push(weekOf(week, startDay, (d) => d.getMonth() === weekEnd.getMonth()))
    } else {
      rows.push(weekOf(week, startDay, () => true))
    }
  }
  // 지나간 주가 두 줄로 나뉘면 오늘 줄이 최대 행 밖으로 밀릴 수 있다 → 그만큼 앞줄을 버린다
  const todayRow = rows.findIndex((row) => row.some((d) => d?.getTime() === today.getTime()))
  const skip = weeksBack === 0 ? Math.max(0, todayRow - maxRows + 1) : 0
  return rows.slice(skip, skip + maxRows)
}

/** 휠로 거슬러 올라갈 수 있는 주 수: 이번 달 1일이 있는 주까지. 그 앞은 '이전 달' 버튼으로 본다 */
export function maxWeeksBack(today: Date, pastWeeks: number, startDay: DayOfWeek): number {
  const firstWeek = startOfWeek(startOfMonth(today), startDay)
  // 반올림: 서머타임이 있는 지역에서는 한 주가 정확히 7 × 24시간이 아닐 수 있다
  const weeks = Math.round((startOfWeek(today, startDay).getTime() - firstWeek.getTime()) / (7 * 86_400_000))
  return Math.max(0, weeks - pastWeeks)
}

/** 날짜가 든 주에서 조건에 맞는 날만 남긴다 */
function weekOf(day: Date, startDay: DayOfWeek, keep: (d: Date) => boolean): WeekRow {
  const start = startOfWeek(day, startDay)
  return Array.from({ length: 7 }, (_, i) => {
    const d = addDays(start, i)
    return keep(d) ? d : null
  })
}

/** first ~ last 를 주 단위 줄로. 범위 밖 칸은 null */
function weeksBetween(first: Date, last: Date, startDay: DayOfWeek): WeekRow[] {
  const rows: WeekRow[] = []
  for (let start = startOfWeek(first, startDay); start <= last; start = addDays(start, 7)) {
    rows.push(weekOf(start, startDay, (d) => d >= first && d <= last))
  }
  return rows
}

/**
 * 줄의 주 번호. ISO 8601 주 번호(월요일 시작, 그 해의 첫 목요일이 든 주가 1주)를 그 줄의 목요일로 계산한다.
 * ISO 주는 목요일이 속한 해를 따르므로, 시작 요일이 무엇이든 줄 하나에 번호 하나가 정해진다.
 *
 * firstWeek(설정 > 고급 > 첫 번째 주)번째 주를 1주로 다시 센다. 그 전 주는 번호가 없다 (null).
 */
export function weekNumber(row: WeekRow, { startDay, firstWeek }: CalendarSettings['week']): number | null {
  const any = row.find((d) => d !== null)!
  const thursday = addDays(startOfWeek(any, startDay), daysAfter(startDay, 4)) // 이 목요일이 속한 해가 주의 해
  const jan1 = new Date(thursday.getFullYear(), 0, 1)
  const dayOfYear = Math.round((thursday.getTime() - jan1.getTime()) / 86_400_000)
  const week = Math.floor(dayOfYear / 7) + 1 - (firstWeek - 1)
  return week >= 1 ? week : null
}

/** 설정 > 고급 > 쉬는 날에 든 요일(0~6)인지 */
export function isRestDay(day: number, { show, days }: CalendarSettings['restDays']): boolean {
  return show && days.includes(DAYS_OF_WEEK[day])
}

/** 쉬는 요일의 글자색 클래스: 토요일은 파랑, 나머지는 빨강. 쉬는 날이 아니면 없음 */
export function restDayColor(day: number, restDays: CalendarSettings['restDays']): string {
  if (!isRestDay(day, restDays)) return ''
  return day === 6 ? 'saturday' : 'sunday'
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
