import { useEffect, useState } from 'react'
import { calendarApi, type LunarDate, type RecurrenceFrequency } from '../api/calendarApi'
import { parseIsoDate, WEEKDAY_NAMES } from './dates'

export const FREQUENCIES: RecurrenceFrequency[] = ['DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY', 'LUNAR_YEARLY']

const NAMES: Record<RecurrenceFrequency, string> = {
  DAILY: '매일',
  WEEKLY: '매주',
  MONTHLY: '매월',
  YEARLY: '매년',
  LUNAR_YEARLY: '매년 음력',
}

/** 주기 이름: "매주 (금요일)". iso = 요일·며칠을 정하는 기준일 */
export function frequencyLabel(frequency: RecurrenceFrequency, iso: string, lunar: LunarDate | null): string {
  if (!iso) return NAMES[frequency] // 날짜를 고르는 중 (빈 칸)
  const date = parseIsoDate(iso)
  switch (frequency) {
    case 'DAILY':
      return NAMES.DAILY
    case 'WEEKLY':
      return `매주 (${WEEKDAY_NAMES[date.getDay()]})`
    case 'MONTHLY':
      return `매월 (${date.getDate()}일)`
    case 'YEARLY':
      return `매년 (${date.getMonth() + 1}월 ${date.getDate()}일)`
    case 'LUNAR_YEARLY':
      return lunar ? `매년 음력 (${lunar.month}월 ${lunar.day}일)` : NAMES.LUNAR_YEARLY
  }
}

/** 그날의 음력. iso 가 없거나 못 받으면 null (이름에서 날짜만 빠진다) */
export function useLunar(iso: string | null): LunarDate | null {
  const [lunar, setLunar] = useState<LunarDate | null>(null)
  useEffect(() => {
    if (!iso) return
    let stale = false
    calendarApi
      .listLunarDates(iso, iso)
      .then(([first]) => !stale && setLunar(first ?? null))
      .catch(() => {})
    return () => {
      stale = true
    }
  }, [iso])
  return lunar?.date === iso ? lunar : null // 날짜가 바뀐 직후 앞 날짜의 음력을 보이지 않게
}
