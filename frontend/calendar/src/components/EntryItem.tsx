import { useState } from 'react'
import type { CalendarEntry } from '../api/calendarApi'
import { formatEntryText } from '../lib/dates'
import { InlineInput } from './InlineInput'

interface Props {
  number: number // 그날 목록에서의 순번 (1부터). 화면 표시용이라 DB 에 저장하지 않는다
  entry: CalendarEntry
  onToggle: (entry: CalendarEntry) => void
  onEdit: (entry: CalendarEntry, text: string) => Promise<boolean>
  onDelete: (entry: CalendarEntry) => void
}

/** 날짜 칸 안의 항목 한 줄: 체크박스 + (시각) 내용 + 삭제 버튼. 더블클릭하면 수정 */
export function EntryItem({ number, entry, onToggle, onEdit, onDelete }: Props) {
  const [editing, setEditing] = useState(false)

  if (editing) {
    return (
      <li className="entry">
        <span className="entry-number">{number}.</span>
        <InlineInput
          initialValue={formatEntryText(entry.time, entry.content)}
          onSubmit={async (text) => {
            await onEdit(entry, text)
            return false // 수정은 한 번 저장하면 닫는다
          }}
          onClose={() => setEditing(false)}
        />
      </li>
    )
  }

  return (
    <li
      className={`entry${entry.done ? ' done' : ''}`}
      onDoubleClick={(e) => {
        e.stopPropagation() // 날짜 칸의 "새 항목 추가" 더블클릭과 구분
        setEditing(true)
      }}
      title="더블클릭해서 수정"
    >
      <span className="entry-number">{number}.</span>
      <input
        type="checkbox"
        checked={entry.done}
        onChange={() => onToggle(entry)}
        onDoubleClick={(e) => e.stopPropagation()}
        aria-label={`${entry.content} 완료`}
      />
      {entry.time && <span className="entry-time">{entry.time}</span>}
      <span className="entry-content">{entry.content}</span>
      <button
        className="entry-delete"
        onClick={() => onDelete(entry)}
        onDoubleClick={(e) => e.stopPropagation()}
        aria-label={`${entry.content} 삭제`}
        title="삭제"
      >
        ×
      </button>
    </li>
  )
}
