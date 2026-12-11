import type { CalendarEntry } from '../api/calendarApi'
import { cellBackground } from '../lib/colors'
import { EntryItem } from './EntryItem'

interface Props {
  date: Date
  inMonth: boolean // 이번 달 날짜인지 (앞뒤 달 날짜는 흐리게)
  isToday: boolean
  isEditing: boolean // 이 날짜의 팝업이 열려 있는지
  monthLabel?: string // 1일인데 위에 탭을 붙일 빈칸이 없을 때, 날짜 옆에 '3월'처럼 표시
  backgroundColor: string | null // 날짜 칸 배경색 (없으면 기본)
  entries: CalendarEntry[]
  /** 더블클릭 → 팝업 열기. 팝업을 이 칸 위치에 띄우려고 칸의 화면 좌표를 넘긴다 */
  onOpen: (anchor: DOMRect) => void
}

/** 달력의 날짜 칸 하나 (보기 전용). 더블클릭하면 그날 목록 편집 팝업이 열린다 */
export function DayCell({ date, inMonth, isToday, isEditing, monthLabel, backgroundColor, entries, onOpen }: Props) {
  const day = date.getDay()

  const classes = [
    'day-cell',
    inMonth ? '' : 'other-month',
    isToday ? 'today' : '',
    isEditing ? 'editing' : '',
    day === 0 ? 'sunday' : day === 6 ? 'saturday' : '',
  ].filter(Boolean).join(' ')

  return (
    <div
      className={classes}
      style={backgroundColor ? { background: cellBackground(backgroundColor) } : undefined}
      onDoubleClick={(e) => onOpen(e.currentTarget.getBoundingClientRect())}>
      <div className="day-number">
        {date.getDate()}
        {monthLabel && <span className="inline-month">{monthLabel}</span>}
      </div>
      <ul className="entries">
        {entries.map((entry, i) => (
          <EntryItem key={entry.id} number={i + 1} entry={entry} />
        ))}
      </ul>
    </div>
  )
}
