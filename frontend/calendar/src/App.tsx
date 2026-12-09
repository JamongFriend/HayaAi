import { useState } from 'react'
import { DayCell } from './components/DayCell'
import { useCalendarEntries } from './hooks/useCalendarEntries'
import { addMonths, startOfMonth, toIsoDate, WEEKDAYS } from './lib/dates'

/** 월간 캘린더 화면 */
export default function App() {
  const [month, setMonth] = useState(() => startOfMonth(new Date()))
  const { grid, byDate, loading, error, clearError, add, edit, toggle, remove } = useCalendarEntries(month)
  const [today] = useState(() => toIsoDate(new Date())) // 처음 한 번만 계산 (렌더링마다 Date 를 부르지 않음)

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

      {error && (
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
              entries={byDate.get(iso) ?? []}
              onAdd={add}
              onToggle={toggle}
              onEdit={edit}
              onDelete={remove}
            />
          )
        })}
      </div>

      <footer className="hint">날짜 칸을 더블클릭해서 추가 · 시각은 앞에 적기 (예: 15:00 회의) · 항목을 더블클릭해서 수정</footer>
    </div>
  )
}
