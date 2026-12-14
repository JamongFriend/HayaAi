import { useEffect, useState } from 'react'
import type { CalendarSettings, DayOfWeek, Shortcut } from '../api/calendarApi'
import { DAYS_OF_WEEK, WEEKDAY_NAMES } from '../lib/dates'
import { keysOf } from '../lib/shortcuts'
import { NumberRow, Section, SettingRow, ToggleRow } from './settingsParts'

/** 서버 WeekOptions.MAX_WEEK 와 같게 */
const MAX_WEEK = 53

type ShortcutName = keyof CalendarSettings['shortcuts']

const SHORTCUTS: { name: ShortcutName; label: string }[] = [
  { name: 'toggleDone', label: '완료한 항목 보이기 / 숨기기' },
  { name: 'saveEdit', label: '편집 창 저장하고 닫기' },
]

interface Props {
  settings: CalendarSettings
  onChange: (settings: CalendarSettings) => void
}

/** 고급 탭: 주 / 쉬는 날 / 단축키 */
export function AdvancedSettingsTab({ settings, onChange }: Props) {
  const { week, restDays, shortcuts } = settings
  const [recording, setRecording] = useState<ShortcutName | null>(null) // 새 키를 기다리는 단축키

  function toggleDay(day: DayOfWeek) {
    const days = restDays.days.includes(day) ? restDays.days.filter((d) => d !== day) : [...restDays.days, day]
    onChange({ ...settings, restDays: { ...restDays, days } })
  }

  const changeShortcut = (name: ShortcutName, patch: Partial<Shortcut>) =>
    onChange({ ...settings, shortcuts: { ...shortcuts, [name]: { ...shortcuts[name], ...patch } } })

  return (
    <>
      <Section title="주">
        <SettingRow label="시작 요일" hint="달력 한 줄의 첫 요일">
          <select
            value={week.startDay}
            onChange={(e) => onChange({ ...settings, week: { ...week, startDay: e.target.value as DayOfWeek } })}
          >
            {DAYS_OF_WEEK.map((day, i) => (
              <option key={day} value={day}>
                {WEEKDAY_NAMES[i]}
              </option>
            ))}
          </select>
        </SettingRow>
        <NumberRow
          label="첫 번째 주"
          hint={
            settings.display.weekNumbers
              ? '올해 몇 번째 주를 1주로 셀지 (개강 주 등). 그 전 주는 번호가 없어요'
              : '캘린더 탭에서 주 번호를 켜면 보여요'
          }
          value={week.firstWeek}
          min={1}
          max={MAX_WEEK}
          onChange={(firstWeek) => onChange({ ...settings, week: { ...week, firstWeek } })}
        />
      </Section>

      <Section title="쉬는 날">
        <ToggleRow
          label="쉬는 날 표시"
          hint="쉬는 요일의 글자색과 배경색을 다르게. 공휴일은 캘린더 탭에서"
          checked={restDays.show}
          onChange={(show) => onChange({ ...settings, restDays: { ...restDays, show } })}
        />
        <div className="day-checks" role="group" aria-label="쉬는 요일">
          {DAYS_OF_WEEK.map((day, i) => (
            <label key={day}>
              <input type="checkbox" checked={restDays.days.includes(day)} disabled={!restDays.show} onChange={() => toggleDay(day)} />
              {WEEKDAY_NAMES[i]}
            </label>
          ))}
        </div>
      </Section>

      <Section title="단축키">
        {SHORTCUTS.map(({ name, label }) => (
          <ShortcutRow
            key={name}
            label={label}
            value={shortcuts[name]}
            taken={SHORTCUTS.filter((s) => s.name !== name).map((s) => shortcuts[s.name].keys)}
            recording={recording === name}
            onRecord={(on) => setRecording(on ? name : null)}
            onChange={(patch) => changeShortcut(name, patch)}
          />
        ))}
        <p className="settings-empty">캘린더 화면이 앞에 있을 때만 동작해요. 키를 누르면 바꿀 수 있어요.</p>
      </Section>
    </>
  )
}

interface ShortcutRowProps {
  label: string
  value: Shortcut
  taken: string[] // 다른 단축키가 쓰는 키
  recording: boolean
  onRecord: (on: boolean) => void
  onChange: (patch: Partial<Shortcut>) => void
}

/** 단축키 한 줄: 키 버튼(누르면 새 키를 기다린다) + 켜기/끄기 */
function ShortcutRow({ label, value, taken, recording, onRecord, onChange }: ShortcutRowProps) {
  const [problem, setProblem] = useState<string | null>(null)

  useEffect(() => {
    if (!recording) return
    const onKey = (e: KeyboardEvent) => {
      // 설정 창(Esc 로 닫기)이나 브라우저 단축키보다 먼저 받는다
      e.preventDefault()
      e.stopPropagation()
      if (['Control', 'Alt', 'Shift', 'Meta'].includes(e.key)) return // 아직 누르는 중
      if (e.key === 'Escape') {
        setProblem(null)
        onRecord(false)
        return
      }
      const keys = keysOf(e)
      if (keys === null) {
        setProblem('Ctrl 이나 Alt 와 글자·숫자·F1~F12 를 함께 눌러 주세요')
      } else if (taken.includes(keys)) {
        setProblem(`${keys} 는 다른 단축키가 쓰고 있어요`)
      } else {
        setProblem(null)
        onRecord(false)
        onChange({ keys })
      }
    }
    window.addEventListener('keydown', onKey, true)
    return () => window.removeEventListener('keydown', onKey, true)
  })

  return (
    <div className="setting-row">
      <span>
        {label}
        {recording && <small role="status">{problem ?? '새 키를 누르세요 (Esc: 취소)'}</small>}
      </span>
      <span className="shortcut-controls">
        <button
          className={`shortcut-keys${recording ? ' recording' : ''}`}
          aria-label={`${label} 단축키 바꾸기, 지금 ${value.keys}`}
          onClick={() => {
            setProblem(null)
            onRecord(!recording)
          }}
        >
          {recording ? '…' : value.keys}
        </button>
        <button
          role="switch"
          aria-checked={value.enabled}
          aria-label={`${label} 단축키`}
          className="switch"
          onClick={() => onChange({ enabled: !value.enabled })}
        />
      </span>
    </div>
  )
}
