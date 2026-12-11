import { useState } from 'react'
import type { CalendarEntry } from '../api/calendarApi'
import { EntryItem } from './EntryItem'
import { InlineInput } from './InlineInput'

interface Props {
  date: Date
  inMonth: boolean // 이번 달 날짜인지 (앞뒤 달 날짜는 흐리게)
  isToday: boolean
  entries: CalendarEntry[]
  onAdd: (date: Date, text: string) => Promise<boolean>
  onToggle: (entry: CalendarEntry) => void
  onEdit: (entry: CalendarEntry, text: string) => Promise<boolean>
  onDelete: (entry: CalendarEntry) => void
}

/** 달력의 날짜 칸 하나. 빈 곳을 더블클릭하면 새 항목 입력창이 열린다 */
export function DayCell({ date, inMonth, isToday, entries, onAdd, onToggle, onEdit, onDelete }: Props) {
  const [adding, setAdding] = useState(false)
  const day = date.getDay()

  const classes = [
    'day-cell',
    inMonth ? '' : 'other-month',
    isToday ? 'today' : '',
    day === 0 ? 'sunday' : day === 6 ? 'saturday' : '',
  ].filter(Boolean).join(' ')

  return (
    <div className={classes} onDoubleClick={() => setAdding(true)}>
      <div className="day-number">{date.getDate()}</div>
      <ul className="entries">
        {entries.map((entry, i) => (
          <EntryItem key={entry.id} number={i + 1} entry={entry} onToggle={onToggle} onEdit={onEdit} onDelete={onDelete} />
        ))}
        {/* 새 항목 입력줄: 다음 번호를 미리 붙여서 목록에 이어 쓰는 것처럼 보이게 한다 */}
        {adding && (
          <li className="entry">
            <span className="entry-number">{entries.length + 1}.</span>
            <InlineInput onSubmit={(text) => onAdd(date, text)} onClose={() => setAdding(false)} />
          </li>
        )}
      </ul>
    </div>
  )
}
