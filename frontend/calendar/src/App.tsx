import { useEffect, useLayoutEffect, useRef, useState, type CSSProperties } from 'react'
import { DayCell } from './components/DayCell'
import { DayEditor } from './components/DayEditor'
import { NextIcon, OptionsIcon, PrevIcon, WindowIcon } from './components/icons'
import { desktop, isDesktop } from './lib/desktop'
import { OptionsMenu } from './components/OptionsMenu'
import { RecurrenceListDialog } from './components/RecurrenceListDialog'
import { SettingsDialog } from './components/SettingsDialog'
import { WindowAdjuster } from './components/WindowAdjuster'
import { useCalendarEntries } from './hooks/useCalendarEntries'
import { useCalendarSettings } from './hooks/useCalendarSettings'
import { useDayInfo } from './hooks/useDayInfo'
import { useToday } from './hooks/useToday'
import { addDays, addMonths, DAYS_OF_WEEK, formatFullDate, restDayColor, startOfMonth, startOfWeek, toIsoDate, WEEKDAY_NAMES, weekNumber, type WeekRow } from './lib/dates'
import { useShortcut } from './lib/shortcuts'
import { playSound } from './lib/sounds'
import { themeVars } from './lib/theme'

/** date 이후의 날이 처음 나오는 줄 번호 (줄은 시간 순서로 놓여 있다) */
function firstRowFrom(rows: WeekRow[], date: Date): number {
  const index = rows.findIndex((row) => row.some((d) => d !== null && d >= date))
  return Math.max(index, 0)
}

/** 팝업이 열린 날짜와, 팝업을 띄울 날짜 칸의 화면 위치 */
interface Editing {
  date: string
  anchor: DOMRect
}

/** 월간 캘린더 화면 */
export default function App() {
  const [month, setMonth] = useState(() => startOfMonth(new Date()))
  const { settings, error: settingsError, save: saveSettings, saveSoon: saveSettingsSoon, reset: resetSettings } = useCalendarSettings()
  const { maxRows, pastWeeks } = settings.layout
  const { display, cellStyle, cellDisplay, cellBehavior, week, restDays, shortcuts } = settings
  const { rows, byDate, backgrounds, loading, error, clearError, reload, saveDay, saveRecurrence, setDone } = useCalendarEntries(
    month,
    settings.layout.style,
    display.monthGap,
    week.startDay,
  )
  const dayInfo = useDayInfo(rows, {
    holidays: settings.holiday.show,
    solarTerms: settings.lunar.showSolarTerms,
    lunar: settings.lunar.showLunar,
  })

  /*
   * 투명도: 칸 배경색(--panel)의 불투명도를 바꾼다. --panel 은 :root 에서 계산되므로 :root 에 값을 넣는다.
   * 지난달·다음 달 칸(--panel-dim)은 기존처럼 조금 더 비치게 비율을 유지한다.
   */
  useEffect(() => {
    const alpha = 1 - display.transparency / 100
    const root = document.documentElement.style
    root.setProperty('--panel-alpha', String(alpha))
    root.setProperty('--panel-dim-alpha', String(alpha * 0.73))
  }, [display.transparency])

  // 칸 배경색도 같은 이유로 :root 에. 기본색이면 지워서 테마(밝은/어두운) 색을 쓴다
  const { calendarBackground } = settings.colors
  useEffect(() => {
    const root = document.documentElement.style
    if (calendarBackground) root.setProperty('--panel-color', calendarBackground)
    else root.removeProperty('--panel-color')
  }, [calendarBackground])
  const todayDate = useToday() // 자정이 지나면 저절로 바뀐다
  const today = toIsoDate(todayDate)
  const viewingOtherMonth =
    month.getFullYear() !== todayDate.getFullYear() || month.getMonth() !== todayDate.getMonth()
  const [editing, setEditing] = useState<Editing | null>(null)
  const [optionsOpen, setOptionsOpen] = useState(false)
  const [settingsOpen, setSettingsOpen] = useState(false)
  const [adjustingWindow, setAdjustingWindow] = useState(false) // 창 위치·크기를 바꾸는 중 (데스크톱 창)
  const [recurrencesOpen, setRecurrencesOpen] = useState(false)

  // 설정 창이 열려 있으면 쉰다 (거기서 새 단축키를 누르는 중일 수 있다)
  useShortcut({ ...shortcuts.toggleDone, enabled: shortcuts.toggleDone.enabled && !settingsOpen }, () =>
    void saveSettings({ ...settings, cellDisplay: { ...cellDisplay, showDone: !cellDisplay.showDone } }),
  )

  /*
   * 지나간 주 표시: 이번 달을 볼 때, 오늘이 있는 주보다 pastWeeks 주 앞의 줄이 맨 위에 오게 스크롤한다.
   * 다른 달이면 맨 위부터. 줄이 최대 행 이하라 스크롤할 게 없으면 브라우저가 0 으로 맞춘다.
   * 그리기 직후(화면에 보이기 전) 스크롤해야 위에서 아래로 튀는 게 안 보여서 useLayoutEffect.
   */
  const gridRef = useRef<HTMLDivElement>(null)
  // 칸 높이 자동 맞춤이면 항목을 불러온 뒤 높이가 바뀌므로 그때 한 번 더 맞춘다 (하루 저장은 loading 이 안 바뀌어 스크롤이 튀지 않는다)
  const heightsPending = cellBehavior.autoHeight && loading
  useLayoutEffect(() => {
    const grid = gridRef.current
    if (!grid) return
    const top = viewingOtherMonth ? 0 : firstRowFrom(rows, addDays(startOfWeek(todayDate, week.startDay), -7 * pastWeeks))
    // 칸 높이 자동 맞춤이면 줄마다 높이가 다르다 → 계산하지 않고 그 줄 첫 칸의 실제 위치를 쓴다
    const cellsPerRow = grid.children.length / rows.length
    const first = grid.children[0] as HTMLElement
    const target = grid.children[top * cellsPerRow] as HTMLElement
    grid.scrollTop = target.offsetTop - first.offsetTop
  }, [rows, todayDate, week.startDay, pastWeeks, maxRows, viewingOtherMonth, cellBehavior.autoHeight, heightsPending])

  /*
   * 최대 행: 한 화면에 maxRows 줄이 들어가는 높이로 줄을 고정하고, 넘치는 줄은 스크롤.
   * 줄이 그보다 적으면(전체 월 4~5줄 등) 남는 높이를 나눠 채운다.
   *
   * 칸 높이 자동 맞춤: 위 높이를 "최소"로 삼고 내용이 많은 줄만 늘어난다.
   * 줄(track)에는 "최소 N%, 넘치면 내용만큼"을 적을 수 없어서, 최소 높이는 칸의 min-height(--row-min)로 준다.
   * cqh = 달력 영역 높이의 1% (index.css 의 .auto-height 가 기준 영역으로 지정)
   */
  const rowCount = rows.length
  const rowHeight = (full: string) => {
    const visible = Math.min(rowCount, maxRows)
    return `max(60px, calc((${full} - ${(visible - 1) * cellStyle.cellGap}px) / ${visible}))`
  }
  const gridStyle = (
    cellBehavior.autoHeight
      ? { gridTemplateRows: `repeat(${rowCount}, max-content)`, '--row-min': rowHeight('100cqh') }
      : { gridTemplateRows: `repeat(${rowCount}, ${rowHeight('100%')})` }
  ) as CSSProperties

  return (
    <div
      className={[
        'calendar',
        display.weekNumbers && 'with-week-numbers',
        display.shadow && 'tile-shadow',
        display.glass && 'tile-glass',
        cellDisplay.singleLine && 'single-line',
        settings.colors.restDayBackground && 'with-rest-day-color',
      ]
        .filter(Boolean)
        .join(' ')}
      style={themeVars(settings)}
    >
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
          {isDesktop && (
            <button
              className="icon-button move-button"
              onMouseDown={(e) => e.button === 0 && void desktop.startMoving()}
              aria-label="창 이동"
              title="누른 채로 끌어서 창 옮기기"
            >
              <WindowIcon />
            </button>
          )}
          <button
            className={`icon-button${optionsOpen ? ' active' : ''}`}
            onClick={() => setOptionsOpen((open) => !open)}
            aria-label="옵션"
            aria-expanded={optionsOpen}
            title="옵션"
          >
            <OptionsIcon />
          </button>
          {optionsOpen && (
            <OptionsMenu
              month={month}
              onJump={setMonth}
              onAdjustWindow={() => setAdjustingWindow(true)}
              onOpenRecurrences={() => setRecurrencesOpen(true)}
              onOpenSettings={() => setSettingsOpen(true)}
              onClose={() => setOptionsOpen(false)}
            />
          )}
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
        {display.weekNumbers && <div className="week-number-head" aria-hidden="true" />}
        {Array.from({ length: 7 }, (_, i) => (DAYS_OF_WEEK.indexOf(week.startDay) + i) % 7).map((day) => (
          <div key={day} className={`weekday ${restDayColor(day, restDays)}`}>
            {WEEKDAY_NAMES[day]}
          </div>
        ))}
      </div>

      {/* 계단 모양 달력 (lib/dates.ts monthRows): 달마다 블록이 끊기고, 빈칸(null)은 배경이 비친다 */}
      <div className={`month-grid${cellBehavior.autoHeight ? ' auto-height' : ''}`} ref={gridRef} style={gridStyle}>
        {rows.map((row, r) => [
          display.weekNumbers && (
            <div key={`week-${r}`} className="week-number">
              {weekNumber(row, week)}
            </div>
          ),
          ...row.map((date, c) => {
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
                holidays={dayInfo.holidays.get(iso) ?? []}
                solarTerms={dayInfo.solarTerms.get(iso) ?? []}
                lunar={dayInfo.lunar.get(iso)}
                backgroundColor={backgrounds.get(iso) ?? null}
                entries={byDate.get(iso) ?? []}
                settings={settings}
                onToggleDone={(entry) => void setDone(entry.id, !entry.done)}
                onOpen={(anchor) => setEditing({ date: iso, anchor })}
              />
            )
          }),
        ])}
      </div>

      <footer className="hint">
        날짜 칸을 더블클릭해서 편집 · 한 줄에 하나씩, Enter로 다음 줄 · 시각은 내용 뒤 괄호에 (예: 알바 (17:30 - 20:30))
      </footer>

      {settingsOpen && (
        <SettingsDialog
          settings={settings}
          error={settingsError}
          onChange={saveSettings}
          onChangeSoon={saveSettingsSoon}
          onReset={resetSettings}
          onClose={() => setSettingsOpen(false)}
        />
      )}

      {adjustingWindow && <WindowAdjuster onClose={() => setAdjustingWindow(false)} />}

      {recurrencesOpen && (
        <RecurrenceListDialog onEntriesChanged={() => void reload()} onClose={() => setRecurrencesOpen(false)} />
      )}

      {editing && (
        <DayEditor
          key={editing.date} // 다른 날짜를 열면 편집 상태를 새로 만든다
          date={editing.date}
          entries={byDate.get(editing.date) ?? []}
          backgroundColor={backgrounds.get(editing.date) ?? null}
          anchor={editing.anchor}
          checkbox={cellDisplay.editorCheckbox}
          saveShortcut={shortcuts.saveEdit}
          error={error}
          onSave={async (input) => {
            const saved = await saveDay(editing.date, input)
            if (saved) playSound(settings.cellSound.editSaved)
            return saved
          }}
          onSaveRecurrence={saveRecurrence}
          onClose={() => {
            clearError()
            setEditing(null)
          }}
        />
      )}
    </div>
  )
}
