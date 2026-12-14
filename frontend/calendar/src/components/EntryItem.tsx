import type { CalendarEntry, EntryMarker } from '../api/calendarApi'

interface Props {
  number: number | null // 칸에 보이는 순번 (1부터), 반복 항목은 번호 없음(null)
  entry: CalendarEntry
  marker: EntryMarker // 앞 표시: 없음 / 번호 / 점
  checkbox: boolean // 완료 체크박스를 보일지
  doneIcon: boolean // 완료한 항목에 ✓ 를 보일지
  onToggleDone: () => void
}

/**
 * 날짜 칸 안의 항목 한 줄: "1. 알바 (17:30 - 20:30)". 완료하면 취소선.
 * 번호는 기본 글자색, 내용만 항목의 글자색으로 칠한다.
 * 체크박스(설정에서 켰을 때)로 완료만 바로 바꿀 수 있고, 나머지 편집은 칸을 더블클릭해서 여는 팝업(DayEditor)에서 한다.
 */
export function EntryItem({ number, entry, marker, checkbox, doneIcon, onToggleDone }: Props) {
  return (
    <li className={`entry${entry.done ? ' done' : ''}`} title={entry.content}>
      {checkbox && (
        <input
          type="checkbox"
          className="entry-check"
          checked={entry.done}
          aria-label={`${entry.content} 완료`}
          onChange={onToggleDone}
          onDoubleClick={(e) => e.stopPropagation()} // 빠르게 두 번 눌러도 편집 팝업이 열리지 않게
        />
      )}
      {marker === 'NUMBER' && number !== null && <span className="entry-number">{number}.</span>}
      {marker === 'DOT' && <span className="entry-dot" aria-hidden="true">•</span>}
      {/* 체크박스가 이미 완료를 보여 주면 ✓ 는 겹치므로 뺀다 */}
      {doneIcon && entry.done && !checkbox && <span className="entry-done-icon" aria-label="완료">✓</span>}
      <span className="entry-content" style={entry.color ? { color: entry.color } : undefined}>
        {entry.content}
      </span>
    </li>
  )
}
