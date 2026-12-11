import { useEffect, useState } from 'react'
import { calendarApi } from '../api/calendarApi'
import { toIsoDate, type WeekRow } from '../lib/dates'

/** 날짜 칸에 곁들이는 정보. 모두 'yyyy-MM-dd' 로 찾는다 */
export interface DayInfo {
  holidays: Map<string, string[]> // 공휴일 이름 (하루에 둘일 수 있음: 어린이날 + 부처님오신날)
  solarTerms: Map<string, string[]> // 24절기 이름
  lunar: Map<string, string> // 음력 표시 ("10.23", "윤6.1")
}

interface Options {
  holidays: boolean
  solarTerms: boolean
  lunar: boolean
}

const EMPTY: DayInfo = { holidays: new Map(), solarTerms: new Map(), lunar: new Map() }

/**
 * 화면에 보이는 기간의 공휴일·절기·음력 (설정 > 캘린더 > 휴일 표시, 음력 및 절기 표시).
 *
 * 항목 불러오기(useCalendarEntries)와 따로 둔 이유: 곁들이는 정보라 실패해도 오류를 띄우지 않고 그냥 안 보여 준다.
 * 꺼진 것은 요청하지 않는다. 공휴일과 절기는 한 API(/api/special-days)에서 종류로 나눈다.
 */
export function useDayInfo(rows: WeekRow[], options: Options): DayInfo {
  const [special, setSpecial] = useState<Pick<DayInfo, 'holidays' | 'solarTerms'>>(EMPTY)
  const [lunar, setLunar] = useState<Map<string, string>>(EMPTY.lunar)

  const days = rows.flat().filter((d): d is Date => d !== null)
  const from = toIsoDate(days[0])
  const to = toIsoDate(days[days.length - 1])
  const wantSpecial = options.holidays || options.solarTerms

  useEffect(() => {
    if (!wantSpecial) return
    let cancelled = false // 달을 빨리 넘기면 늦게 온 이전 응답을 버린다
    calendarApi
      .listSpecialDays(from, to)
      .then((list) => {
        if (cancelled) return
        const holidays = new Map<string, string[]>()
        const solarTerms = new Map<string, string[]>()
        for (const d of list) {
          const map = d.kind === 'HOLIDAY' ? holidays : solarTerms
          map.set(d.date, [...(map.get(d.date) ?? []), d.name])
        }
        setSpecial({ holidays, solarTerms })
      })
      .catch(() => !cancelled && setSpecial(EMPTY))
    return () => {
      cancelled = true
    }
  }, [from, to, wantSpecial])

  useEffect(() => {
    if (!options.lunar) return
    let cancelled = false
    calendarApi
      .listLunarDates(from, to)
      .then((list) => !cancelled && setLunar(new Map(list.map((l) => [l.date, l.label]))))
      .catch(() => !cancelled && setLunar(EMPTY.lunar))
    return () => {
      cancelled = true
    }
  }, [from, to, options.lunar])

  return {
    holidays: options.holidays ? special.holidays : EMPTY.holidays,
    solarTerms: options.solarTerms ? special.solarTerms : EMPTY.solarTerms,
    lunar: options.lunar ? lunar : EMPTY.lunar,
  }
}
