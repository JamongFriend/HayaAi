import { useState } from 'react'
import { DayCell } from './components/DayCell'
import { DayEditor } from './components/DayEditor'
import { NextIcon, OptionsIcon, PrevIcon } from './components/icons'
import { OptionsMenu } from './components/OptionsMenu'
import { useCalendarEntries } from './hooks/useCalendarEntries'
import { useToday } from './hooks/useToday'
import { addMonths, formatFullDate, startOfMonth, toIsoDate, WEEKDAY_NAMES } from './lib/dates'

/** 팝업이 열린 날짜와, 팝업을 띄울 날짜 칸의 화면 위치 */
interface Editing {
  date: string
  anchor: DOMRect
}

/** 월간 캘린더 화면 */
export default function App() {
  const [month, setMonth] = useState(() => startOfMonth(new Date()))
  const { rows, byDate, backgrounds, loading, error, clearError, saveDay } = useCalendarEntries(month)
  const todayDate = useToday() // 자정이 지나면 저절로 바뀐다
  const today = toIsoDate(todayDate)
  const viewingOtherMonth =
    month.getFullYear() !== todayDate.getFullYear() || month.getMonth() !== todayDate.getMonth()
  const [editing, setEditing] = useState<Editing | null>(null)
  const [optionsOpen, setOptionsOpen] = useState(false)

  return (
    <div className="calendar">
      {/* 3칸: 왼쪽(상태) / 가운데(날짜) / 오른쪽(버튼). 양옆 칸 너비를 같게 둬서 날짜가 정확히 가운데에 온다 */}
      <header className="calendar-header">
        <div className="header-left">{loading && <span className="loading">불러오는 중…</span>}</div>

        {/*
          제목은 오늘 날짜 (연월일 요일). 누르면 이번 달로 돌아온다.
          다른 달을 보고 있을 때만 그 달을 옆에 작게 표시한다 (제목만으로는 지금 몇 월을 보는지 알 수 없으므로)
        */}
        <h1 className="header-title">
          <button className="month-title" onClick={() => setMonth(startOfMonth(todayDate))} title="이번 달로">
            {formatFullDate(todayDate)}
          </button>
          {viewingOtherMonth && (
            <span className="viewing-month">
              {month.getFullYear()}년 {month.getMonth() + 1}월
            </span>
          )}
        </h1>

        <div className="header-right">
          <button className="icon-button" onClick={() => setMonth((m) => addMonths(m, -1))} aria-label="이전 달" title="이전 달">
            <PrevIcon />
          </button>
          <button className="icon-button" onClick={() => setMonth((m) => addMonths(m, 1))} aria-label="다음 달" title="다음 달">
            <NextIcon />
          </button>
          <button
            className={`icon-button${optionsOpen ? ' active' : ''}`}
            onClick={() => setOptionsOpen((open) => !open)}
            aria-label="옵션"
            aria-expanded={optionsOpen}
            title="옵션"
          >
            <OptionsIcon />
          </button>
          {optionsOpen && <OptionsMenu month={month} onJump={setMonth} onClose={() => setOptionsOpen(false)} />}
        </div>
      </header>

      {/* 팝업이 열려 있을 때의 오류는 팝업 안에 보여 준다 */}
      {error && !editing && (
        <div className="error-banner" role="alert">
          {error}
          <button onClick={clearError} aria-label="닫기">×</button>
        </div>
      )}

      <div className="weekdays">
        {WEEKDAY_NAMES.map((w, i) => (
          <div key={w} className={`weekday${i === 0 ? ' sunday' : i === 6 ? ' saturday' : ''}`}>
            {w}
          </div>
        ))}
      </div>

      {/* 계단 모양 달력 (lib/dates.ts monthRows): 달마다 블록이 끊기고, 빈칸(null)은 배경이 비친다 */}
      <div className="month-grid" style={{ gridTemplateRows: `repeat(${rows.length}, minmax(84px, 1fr))` }}>
        {rows.map((row, r) =>
          row.map((date, c) => {
            if (date === null) {
              // 바로 아래 칸이 어느 달의 1일이면 이 빈칸에 "12월" 탭을 붙인다
              const below = rows[r + 1]?.[c]
              return below?.getDate() === 1 ? (
                <div key={`empty-${r}-${c}`} className="empty-cell month-tab-slot">
                  <span className="month-tab">{below.getMonth() + 1}월</span>
                </div>
              ) : (
                <div key={`empty-${r}-${c}`} className="empty-cell" />
              )
            }
            const iso = toIsoDate(date)
            // 1일 위 칸이 비어 있지 않으면(1일이 일요일인 달 등) 탭 대신 칸 안에 달을 표시한다
            const inlineMonth = date.getDate() === 1 && !(r > 0 && rows[r - 1][c] === null)
            return (
              <DayCell
                key={iso}
                date={date}
                inMonth={date.getMonth() === month.getMonth()}
                isToday={iso === today}
                isEditing={editing?.date === iso}
                monthLabel={inlineMonth ? `${date.getMonth() + 1}월` : undefined}
                backgroundColor={backgrounds.get(iso) ?? null}
                entries={byDate.get(iso) ?? []}
                onOpen={(anchor) => setEditing({ date: iso, anchor })}
              />
            )
          }),
        )}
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
