import { useEffect, useMemo, useRef, useState, type WheelEvent } from 'react'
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
import { addMonths, DAYS_OF_WEEK, formatFullDate, maxWeeksBack, monthRows, restDayColor, rowsAroundToday, startOfMonth, toIsoDate, WEEKDAY_NAMES, weekNumber } from './lib/dates'
import { useShortcut } from './lib/shortcuts'
import { playSound } from './lib/sounds'
import { themeVars } from './lib/theme'

/** 팝업이 열린 날짜와, 팝업을 띄울 날짜 칸의 화면 위치 */
interface Editing {
  date: string
  anchor: DOMRect
}

/** 월간 캘린더 화면 */
export default function App() {
  const [month, setMonth] = useState(() => startOfMonth(new Date()))
  const { settings, error: settingsError, save: saveSettings, saveSoon: saveSettingsSoon, reset: resetSettings } = useCalendarSettings()
  const { display, cellDisplay, cellBehavior, week, restDays, shortcuts } = settings
  const todayDate = useToday() // 자정이 지나면 저절로 바뀐다
  const today = toIsoDate(todayDate)
  const viewingOtherMonth =
    month.getFullYear() !== todayDate.getFullYear() || month.getMonth() !== todayDate.getMonth()

  /*
   * 보여 줄 줄(주). 변동 월로 이번 달을 볼 때만 오늘을 기준으로 정해진 줄 수를 보여 주고 (지나간 주 표시, 최대 행),
   * 다른 달이나 전체 월은 그 달의 모든 줄을 보여 준다.
   */
  const { layout } = settings
  const aroundToday = layout.style === 'ROLLING_MONTH' && !viewingOtherMonth
  const [scrolledBack, setScrolledBack] = useState(0) // 휠로 거슬러 올라간 주 수
  const weeksBack = Math.min(scrolledBack, maxWeeksBack(todayDate, layout.pastWeeks, week.startDay))
  const rows = useMemo(
    () =>
      aroundToday
        ? rowsAroundToday(todayDate, layout, display.monthGap, week.startDay, weeksBack)
        : monthRows(month, layout.style, display.monthGap, week.startDay),
    [aroundToday, todayDate, layout, display.monthGap, week.startDay, weeksBack, month],
  )

  /** 달 이동. 휠로 올라가 있던 것은 처음으로 되돌린다 */
  function goToMonth(next: Date) {
    setScrolledBack(0)
    setMonth(next)
  }

  /** 휠: 오늘 기준 화면에서 빠진 이번 달 앞쪽 주를 한 주씩 본다 */
  const wheelDistance = useRef(0)
  function onWheel(e: WheelEvent) {
    if (!aroundToday) return
    const cell = (e.target as Element).closest('.day-cell')
    if (cell && cell.scrollHeight > cell.clientHeight) return // 항목이 많은 칸은 그 칸 안에서 스크롤
    // 터치패드는 작은 값을 여러 번 보낸다 → 휠 한 칸(100)만큼 모일 때마다 한 주
    if (Math.sign(e.deltaY) !== Math.sign(wheelDistance.current)) wheelDistance.current = 0
    wheelDistance.current += e.deltaY
    const steps = Math.trunc(wheelDistance.current / 100)
    if (steps === 0) return
    wheelDistance.current -= steps * 100
    setScrolledBack(Math.max(0, Math.min(weeksBack - steps, maxWeeksBack(todayDate, layout.pastWeeks, week.startDay))))
  }

  const { byDate, backgrounds, loading, error, clearError, reload, saveDay, saveRecurrence, setDone } = useCalendarEntries(rows)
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
   * 모든 줄이 늘 창 높이에 맞게 들어간다 (스크롤 없음). 창 크기나 줄 수가 바뀌면 브라우저가 알아서 다시 나눈다.
   * 기본: 똑같이 나눈다. minmax 의 0 이 없으면 내용이 많은 줄이 늘어나 창을 넘친다.
   * 칸 높이 자동 맞춤: 똑같이 나눈 높이의 60%는 지키고, 남는 높이를 내용이 많은 줄부터 준다.
   */
  const rowHeight = cellBehavior.autoHeight ? `minmax(${60 / rows.length}%, auto)` : 'minmax(0, 1fr)'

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
          <button className="month-title" onClick={() => goToMonth(startOfMonth(todayDate))} title="이번 달로">
            {formatFullDate(todayDate)}
          </button>
          {viewingOtherMonth && (
            <span className="viewing-month">
              {month.getFullYear()}년 {month.getMonth() + 1}월
            </span>
          )}
        </h1>

        <div className="header-right">
          <button className="icon-button" onClick={() => goToMonth(addMonths(month, -1))} aria-label="이전 달" title="이전 달">
            <PrevIcon />
          </button>
          <button className="icon-button" onClick={() => goToMonth(addMonths(month, 1))} aria-label="다음 달" title="다음 달">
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
              onJump={goToMonth}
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
      <div className="month-grid" onWheel={onWheel} style={{ gridTemplateRows: `repeat(${rows.length}, ${rowHeight})` }}>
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
