import type { CalendarEntry, CalendarSettings } from '../api/calendarApi'
import { cellBackground } from '../lib/colors'
import { isRestDay, restDayColor } from '../lib/dates'
import { arrangeEntries, isRecurring } from '../lib/entries'
import { EntryItem } from './EntryItem'

interface Props {
  date: Date
  inMonth: boolean // 이번 달 날짜인지 (앞뒤 달 날짜는 흐리게)
  isToday: boolean
  isEditing: boolean // 이 날짜의 팝업이 열려 있는지
  monthLabel?: string // 1일인데 위에 탭을 붙일 빈칸이 없을 때, 날짜 옆에 '3월'처럼 표시
  holidays: string[] // 이 날의 공휴일 이름 (있으면 날짜를 빨갛게)
  solarTerms: string[] // 24절기 이름 (색은 그대로, 옅게)
  lunar?: string // 음력 ("10.23")
  backgroundColor: string | null // 날짜 칸 배경색 (없으면 기본)
  entries: CalendarEntry[] // 그날 전체 (적은 순서). 숨기기·정렬은 설정에 따라 여기서 한다
  settings: CalendarSettings
  onToggleDone: (entry: CalendarEntry) => void
  /** 더블클릭 → 팝업 열기. 팝업을 이 칸 위치에 띄우려고 칸의 화면 좌표를 넘긴다 */
  onOpen: (anchor: DOMRect) => void
}

/** 달력의 날짜 칸 하나. 더블클릭하면 그날 목록 편집 팝업이 열린다 */
export function DayCell(props: Props) {
  const { date, inMonth, isToday, isEditing, monthLabel, holidays, solarTerms, lunar, backgroundColor, entries, settings, onToggleDone, onOpen } = props
  const { cellStyle, cellDisplay, cellBehavior, restDays } = settings
  const day = date.getDay()
  const visible = arrangeEntries(entries, cellDisplay.showDone, cellBehavior)
  const pinnedCount = visible.filter(isRecurring).length // 맨 위의 반복 항목 수. 번호는 그 아래부터 1번

  const classes = [
    'day-cell',
    inMonth ? '' : 'other-month',
    isToday ? 'today' : '',
    isEditing ? 'editing' : '',
    holidays.length > 0 || isRestDay(day, restDays) ? 'rest-day' : '', // 배경색 (설정 > 글꼴 및 색상 > 쉬는 날 배경)
    // 공휴일은 일요일처럼 빨갛게 (토요일인 공휴일도 빨강)
    holidays.length > 0 ? 'sunday' : restDayColor(day, restDays),
  ].filter(Boolean).join(' ')

  return (
    <div
      className={classes}
      style={backgroundColor ? { background: cellBackground(backgroundColor) } : undefined}
      onDoubleClick={(e) => onOpen(e.currentTarget.getBoundingClientRect())}>
      <div className="day-number">
        {date.getDate()}
        {monthLabel && <span className="inline-month">{monthLabel}</span>}
        {holidays.length > 0 && (
          <span className="holiday-name" title={holidays.join(', ')}>
            {holidays.join(' · ')}
          </span>
        )}
        {solarTerms.length > 0 && <span className="solar-term">{solarTerms.join(' · ')}</span>}
        {lunar && (
          <span className="lunar-date" title={`음력 ${lunar}`}>
            {lunar}
          </span>
        )}
      </div>
      <ul className="entries">
        {visible.map((entry, i) => (
          <EntryItem
            key={entry.id}
            number={i < pinnedCount ? null : i - pinnedCount + 1}
            entry={entry}
            marker={cellStyle.marker}
            checkbox={cellDisplay.cellCheckbox}
            doneIcon={cellDisplay.doneIcon}
            onToggleDone={() => onToggleDone(entry)}
          />
        ))}
      </ul>
    </div>
  )
}
