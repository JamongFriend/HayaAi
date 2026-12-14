import { useEffect, useState } from 'react'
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
}

/**
 * 캘린더 설정 읽기/저장. 설정 창에서 고르는 즉시 화면에 반영하고(낙관적 업데이트) 서버에 저장한다.
 * 저장이 실패하면 이전 값으로 되돌리고 오류를 알려 준다.
 */
export function useCalendarSettings() {
  const [settings, setSettings] = useState<CalendarSettings>(DEFAULT_SETTINGS)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    calendarApi
      .getSettings()
      .then(setSettings)
      .catch((e) => setError(messageOf(e)))
  }, [])

  async function save(next: CalendarSettings) {
    const previous = settings
    setSettings(next) // 먼저 화면에 반영
    try {
      setSettings(await calendarApi.saveSettings(next))
      setError(null)
    } catch (e) {
      setSettings(previous)
      setError(messageOf(e))
    }
  }

  async function reset() {
    try {
      setSettings(await calendarApi.resetSettings())
      setError(null)
    } catch (e) {
      setError(messageOf(e))
    }
  }

  return { settings, error, save, reset }
}

function messageOf(e: unknown): string {
  if (e instanceof ApiError) return e.message
  return '설정을 처리하지 못했어요.'
}
