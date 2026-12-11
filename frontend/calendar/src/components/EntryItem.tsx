import type { CalendarEntry } from '../api/calendarApi'

interface Props {
  number: number // 그날 목록에서의 순번 (1부터)
  entry: CalendarEntry
}

/**
 * 날짜 칸 안의 항목 한 줄 (보기 전용): "1. 알바 (17:30 - 20:30)". 완료하면 취소선.
 * 번호는 기본 글자색, 내용만 항목의 글자색으로 칠한다.
 * 추가/수정/완료/색은 날짜 칸을 더블클릭해서 여는 팝업(DayEditor)에서 한다.
 */
export function EntryItem({ number, entry }: Props) {
  return (
    <li className={`entry${entry.done ? ' done' : ''}`} title={entry.content}>
      <span className="entry-number">{number}.</span>
      <span className="entry-content" style={entry.color ? { color: entry.color } : undefined}>
        {entry.content}
      </span>
    </li>
  )
}
