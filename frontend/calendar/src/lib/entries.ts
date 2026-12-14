import type { CalendarEntry, CalendarSettings } from '../api/calendarApi'

/** 반복 항목을 맨 위로. 달력 칸과 편집 팝업이 같은 순서로 보이게 함께 쓴다 */
export function recurringFirst(entries: CalendarEntry[]): CalendarEntry[] {
  return [...entries].sort((a, b) => Number(isRecurring(b)) - Number(isRecurring(a)))
}

export function isRecurring(entry: CalendarEntry): boolean {
  return entry.recurrenceId !== null
}

/**
 * 달력 칸에 보일 항목을 고르고 순서를 정한다 (설정 > 셀 > 표시, 동작).
 *
 * 보이는 모습만 바꾼다: 서버에 저장된 순서(position)와 편집 팝업의 목록은 적은 그대로다.
 * 반복 항목은 설정과 상관없이 늘 맨 위이고, 아래 정렬은 반복 항목끼리·보통 항목끼리 따로 한다.
 * → 설정을 끄면 원래대로 돌아오고, 숨긴 완료 항목이 팝업 저장 때 지워지는 일도 없다.
 */
export function arrangeEntries(
  entries: CalendarEntry[],
  showDone: boolean,
  { doneToBottom, sortByTime }: CalendarSettings['cellBehavior'],
): CalendarEntry[] {
  const visible = showDone ? entries : entries.filter((e) => !e.done)
  // sort 는 같은 순위끼리 원래 순서를 지킨다(안정 정렬) → 나머지는 적은 순서 그대로
  const sorted = [...visible].sort((a, b) => {
    if (doneToBottom && a.done !== b.done) return a.done ? 1 : -1
    if (sortByTime) return compareTime(a.time, b.time)
    return 0
  })
  return recurringFirst(sorted)
}

/** 이른 시각 먼저, 시각 없는 항목은 뒤로. 'HH:mm' 은 글자 순서가 곧 시간 순서다 */
function compareTime(a: string | null, b: string | null): number {
  if (a === b) return 0
  if (a === null) return 1
  if (b === null) return -1
  return a < b ? -1 : 1
}
