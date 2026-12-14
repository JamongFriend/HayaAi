import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { calendarApi, errorMessage, type CalendarEntry, type Day, type DayInput, type RecurrenceInput } from '../api/calendarApi'
import { toIsoDate, type WeekRow } from '../lib/dates'

/**
 * 화면에 보이는 줄(App.tsx 가 정한다)의 항목과 날짜 배경색을 불러오고, 하루를 저장한 뒤 화면 상태를 맞춘다.
 * 화면 컴포넌트는 API 호출 방법을 몰라도 되도록 여기에 모았다.
 */
export function useCalendarEntries(rows: WeekRow[]) {
  const [entries, setEntries] = useState<CalendarEntry[]>([])
  const [backgrounds, setBackgrounds] = useState<Map<string, string>>(new Map()) // 'yyyy-MM-dd' → '#rrggbb'
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // 화면에 보이는 첫 날 ~ 마지막 날 (빈칸 null 은 건너뛴다)
  const days = rows.flat().filter((d): d is Date => d !== null)
  const from = toIsoDate(days[0])
  const to = toIsoDate(days[days.length - 1])

  // 휠이나 달 이동으로 요청이 겹치면 늦게 온 예전 응답은 버린다 (안 그러면 지금 화면에 다른 기간의 항목이 남는다)
  const latestRequest = useRef(0)

  const reload = useCallback(async () => {
    const request = ++latestRequest.current
    setLoading(true)
    try {
      // 두 요청은 서로 기다릴 필요가 없어서 동시에 보낸다
      const [list, styles] = await Promise.all([calendarApi.list(from, to), calendarApi.listDayStyles(from, to)])
      if (request !== latestRequest.current) return
      setEntries(list)
      setBackgrounds(new Map(styles.flatMap((s): [string, string][] => (s.backgroundColor ? [[s.date, s.backgroundColor]] : []))))
      setError(null)
    } catch (e) {
      if (request === latestRequest.current) setError(errorMessage(e))
    } finally {
      if (request === latestRequest.current) setLoading(false)
    }
  }, [from, to])

  useEffect(() => {
    void reload()
  }, [reload])

  /** 날짜별로 묶기: 'yyyy-MM-dd' → 항목 목록 (서버가 이미 적은 순서로 정렬해서 준다) */
  const byDate = useMemo(() => {
    const map = new Map<string, CalendarEntry[]>()
    for (const entry of entries) {
      const list = map.get(entry.date) ?? []
      list.push(entry)
      map.set(entry.date, list)
    }
    return map
  }, [entries])

  /**
   * 하루 저장. 성공하면 그날 항목과 배경색만 서버 응답으로 갈아 끼운다 (한 달 전체를 다시 불러오지 않음).
   * 실패하면 오류 메시지를 띄우고 null → 팝업은 열어 둔 채 쓴 내용을 보존한다.
   */
  async function saveDay(date: string, input: DayInput): Promise<Day | null> {
    try {
      const saved = await calendarApi.saveDay(date, input)
      setEntries((prev) => [...prev.filter((e) => e.date !== date), ...saved.entries])
      setBackgrounds((prev) => {
        const next = new Map(prev)
        if (saved.backgroundColor) next.set(date, saved.backgroundColor)
        else next.delete(date)
        return next
      })
      setError(null)
      return saved
    } catch (e) {
      setError(errorMessage(e))
      return null
    }
  }

  /** 반복 걸기/바꾸기 (input), 끝내기 (null). 여러 날이 한꺼번에 바뀌므로 화면 전체를 다시 불러온다 */
  async function saveRecurrence(id: number, input: RecurrenceInput | null): Promise<boolean> {
    try {
      if (input) await calendarApi.repeat(id, input)
      else await calendarApi.stopRepeat(id)
    } catch (e) {
      setError(errorMessage(e))
      return false
    }
    await reload()
    return true
  }

  /** 항목 하나의 완료만 바꾼다 (달력 칸의 체크박스). 성공하면 서버가 돌려준 항목으로 갈아 끼운다 */
  async function setDone(id: number, done: boolean) {
    try {
      const saved = await calendarApi.setDone(id, done)
      setEntries((prev) => prev.map((e) => (e.id === id ? saved : e)))
      setError(null)
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  return { byDate, backgrounds, loading, error, clearError: () => setError(null), reload, saveDay, saveRecurrence, setDone }
}
