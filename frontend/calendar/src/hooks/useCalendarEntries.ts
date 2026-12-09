import { useCallback, useEffect, useMemo, useState } from 'react'
import { ApiError, calendarApi, type CalendarEntry } from '../api/calendarApi'
import { monthGrid, parseEntryText, toIsoDate } from '../lib/dates'

/**
 * 한 달 화면(42일)의 항목을 불러오고, 추가/수정/완료/삭제 후 화면 상태를 맞춘다.
 * 화면 컴포넌트는 API 호출 방법을 몰라도 되도록 여기에 모았다.
 */
export function useCalendarEntries(month: Date) {
  const [entries, setEntries] = useState<CalendarEntry[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const grid = useMemo(() => monthGrid(month), [month])
  const from = toIsoDate(grid[0])
  const to = toIsoDate(grid[grid.length - 1])

  const reload = useCallback(async () => {
    setLoading(true)
    try {
      setEntries(await calendarApi.list(from, to))
      setError(null)
    } catch (e) {
      setError(messageOf(e))
    } finally {
      setLoading(false)
    }
  }, [from, to])

  useEffect(() => {
    void reload()
  }, [reload])

  /** 날짜별로 묶기: 'yyyy-MM-dd' → 항목 목록 (서버가 이미 시각 순으로 정렬해서 준다) */
  const byDate = useMemo(() => {
    const map = new Map<string, CalendarEntry[]>()
    for (const entry of entries) {
      const list = map.get(entry.date) ?? []
      list.push(entry)
      map.set(entry.date, list)
    }
    return map
  }, [entries])

  /** 실패하면 오류 메시지를 띄우고 false (입력창은 열어 둔 채 내용을 보존) */
  async function run(action: () => Promise<void>): Promise<boolean> {
    try {
      await action()
      setError(null)
      return true
    } catch (e) {
      setError(messageOf(e))
      return false
    }
  }

  const add = (date: Date, text: string) =>
    run(async () => {
      const { time, content } = parseEntryText(text)
      await calendarApi.create({ date: toIsoDate(date), time, content })
      await reload() // 시각 순서대로 다시 정렬된 목록을 받는다
    })

  const edit = (entry: CalendarEntry, text: string) =>
    run(async () => {
      const { time, content } = parseEntryText(text)
      await calendarApi.update(entry.id, { date: entry.date, time, content })
      await reload()
    })

  const toggle = (entry: CalendarEntry) =>
    run(async () => {
      const updated = await calendarApi.setDone(entry.id, !entry.done)
      setEntries((prev) => prev.map((e) => (e.id === updated.id ? updated : e)))
    })

  const remove = (entry: CalendarEntry) =>
    run(async () => {
      await calendarApi.remove(entry.id)
      setEntries((prev) => prev.filter((e) => e.id !== entry.id))
    })

  return { grid, byDate, loading, error, clearError: () => setError(null), add, edit, toggle, remove }
}

function messageOf(e: unknown): string {
  if (e instanceof ApiError) return e.message
  return '알 수 없는 오류가 발생했어요.'
}
