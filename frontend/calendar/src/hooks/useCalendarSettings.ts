import { useEffect, useRef, useState } from 'react'
import { ApiError, calendarApi, type CalendarSettings } from '../api/calendarApi'

/**
 * 서버에서 설정을 받기 전 첫 화면에 쓰는 값. 서버 기본값(CalendarSetting.defaults)과 같게 둔다.
 * (받기 전까지 빈 화면을 보여 주는 것보다, 대부분의 경우 그대로 맞는 기본값으로 먼저 그리는 편이 낫다)
 */
export const DEFAULT_SETTINGS: CalendarSettings = {
  layout: { style: 'ROLLING_MONTH', maxRows: 6, pastWeeks: 1 },
  display: { monthGap: true, weekNumbers: false, shadow: false, glass: false, transparency: 20 },
  holiday: { show: true },
  lunar: { showLunar: false, showSolarTerms: true },
  cellStyle: { marker: 'NUMBER', cellGap: 2, lineGap: 0 },
  cellDisplay: { editorCheckbox: true, cellCheckbox: false, singleLine: false, showDone: true, doneIcon: true },
  cellBehavior: { doneToBottom: false, sortByTime: false, autoHeight: false },
  cellSound: { editSaved: 'NONE' },
  calendarFont: { family: null, size: 13, bold: true, italic: false, color: null },
  entryFont: { family: null, size: 13, bold: false, italic: false, color: null },
  colors: {
    calendarBackground: null,
    restDayBackground: null,
    todayBorder: null,
    headerButton: null,
    holidayText: null,
    solarTermText: null,
  },
  week: { startDay: 'SUNDAY', firstWeek: 1 },
  restDays: { show: true, days: ['SATURDAY', 'SUNDAY'] },
  shortcuts: { toggleDone: { enabled: false, keys: 'Ctrl+Alt+F' }, saveEdit: { enabled: false, keys: 'Ctrl+Alt+E' } },
}

/** 색을 끄는 동안처럼 값이 계속 바뀔 때, 이만큼 멈추면 저장한다 */
const SAVE_DELAY_MS = 400

/**
 * 캘린더 설정 읽기/저장. 설정 창에서 고르는 즉시 화면에 반영하고(낙관적 업데이트) 서버에 저장한다.
 * 저장이 실패하면 이전 값으로 되돌리고 오류를 알려 준다.
 */
export function useCalendarSettings() {
  const [settings, setSettings] = useState<CalendarSettings>(DEFAULT_SETTINGS)
  const [error, setError] = useState<string | null>(null)
  const saved = useRef<CalendarSettings>(DEFAULT_SETTINGS) // 서버에 저장된 마지막 값 (실패하면 여기로 되돌린다)
  const latest = useRef(0) // 마지막 변경 번호. 늦게 온 이전 응답이 새로 고른 값을 덮어쓰지 않게
  const timer = useRef<number | undefined>(undefined)

  useEffect(() => {
    calendarApi
      .getSettings()
      .then((loaded) => {
        saved.current = loaded
        if (latest.current === 0) setSettings(loaded)
      })
      .catch((e) => setError(messageOf(e)))
  }, [])

  async function save(next: CalendarSettings) {
    setSettings(next) // 먼저 화면에 반영
    await send(() => calendarApi.saveSettings(next))
  }

  /** 화면에는 바로 반영하고, 저장은 값이 멈춘 뒤 한 번만 (색을 끄는 동안 요청 수십 번 방지) */
  function saveSoon(next: CalendarSettings) {
    latest.current++
    setSettings(next)
    window.clearTimeout(timer.current)
    timer.current = window.setTimeout(() => void save(next), SAVE_DELAY_MS)
  }

  async function reset() {
    await send(() => calendarApi.resetSettings())
  }

  async function send(request: () => Promise<CalendarSettings>) {
    window.clearTimeout(timer.current) // 예약된 이전 값 저장은 취소
    const id = ++latest.current
    try {
      const result = await request()
      saved.current = result
      if (id !== latest.current) return // 그 사이 또 바꿨다
      setSettings(result)
      setError(null)
    } catch (e) {
      if (id !== latest.current) return
      setSettings(saved.current)
      setError(messageOf(e))
    }
  }

  return { settings, error, save, saveSoon, reset }
}

function messageOf(e: unknown): string {
  if (e instanceof ApiError) return e.message
  return '설정을 처리하지 못했어요.'
}
