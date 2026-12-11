import { useState } from 'react'
import { DayCell } from './components/DayCell'
import { DayEditor } from './components/DayEditor'
import { useCalendarEntries } from './hooks/useCalendarEntries'
import { addMonths, startOfMonth, toIsoDate, WEEKDAYS } from './lib/dates'

/** 팝업이 열린 날짜와, 팝업을 띄울 날짜 칸의 화면 위치 */
interface Editing {
  date: string
  anchor: DOMRect
}

/** 월간 캘린더 화면 */
export default function App() {
  const [month, setMonth] = useState(() => startOfMonth(new Date()))
  const { grid, byDate, backgrounds, loading, error, clearError, saveDay } = useCalendarEntries(month)
  const [today] = useState(() => toIsoDate(new Date())) // 처음 한 번만 계산 (렌더링마다 Date 를 부르지 않음)
  const [editing, setEditing] = useState<Editing | null>(null)

  return (
    <div className="calendar">
      <header className="calendar-header">
        <button onClick={() => setMonth((m) => addMonths(m, -1))} aria-label="이전 달">‹</button>
        <h1>
          {month.getFullYear()}년 {month.getMonth() + 1}월
        </h1>
        <button onClick={() => setMonth((m) => addMonths(m, 1))} aria-label="다음 달">›</button>
        <button className="today-button" onClick={() => setMonth(startOfMonth(new Date()))}>
          오늘
        </button>
        {loading && <span className="loading">불러오는 중…</span>}
      </header>

      {/* 팝업이 열려 있을 때의 오류는 팝업 안에 보여 준다 */}
      {error && !editing && (
        <div className="error-banner" role="alert">
          {error}
          <button onClick={clearError} aria-label="닫기">×</button>
        </div>
      )}

      <div className="weekdays">
        {WEEKDAYS.map((w, i) => (
          <div key={w} className={i === 0 ? 'sunday' : i === 6 ? 'saturday' : ''}>
            {w}
          </div>
        ))}
      </div>

      <div className="month-grid">
        {grid.map((date) => {
          const iso = toIsoDate(date)
          return (
            <DayCell
              key={iso}
              date={date}
              inMonth={date.getMonth() === month.getMonth()}
              isToday={iso === today}
              isEditing={editing?.date === iso}
              backgroundColor={backgrounds.get(iso) ?? null}
              entries={byDate.get(iso) ?? []}
              onOpen={(anchor) => setEditing({ date: iso, anchor })}
            />
          )
        })}
      </div>

      <footer className="hint">
        날짜 칸을 더블클릭해서 편집 · 한 줄에 하나씩, Enter로 다음 줄 · 시각은 내용 뒤 괄호에 (예: 알바 (17:30 - 20:30))
      </footer>

      {editing && (
        <DayEditor
          key={editing.date} // 다른 날짜를 열면 편집 상태를 새로 만든다
          date={editing.date}
          entries={byDate.get(editing.date) ?? []}
          backgroundColor={backgrounds.get(editing.date) ?? null}
          anchor={editing.anchor}
          error={error}
          onSave={(input) => saveDay(editing.date, input)}
          onClose={() => {
            clearError()
            setEditing(null)
          }}
        />
      )}
    </div>
  )
}
