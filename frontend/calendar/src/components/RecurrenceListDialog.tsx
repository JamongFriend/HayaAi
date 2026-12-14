import { useCallback, useEffect, useState } from 'react'
import { calendarApi, errorMessage, type RecurrenceSummary } from '../api/calendarApi'
import { formatKoreanDate, toIsoDate } from '../lib/dates'
import { frequencyLabel, useLunar } from '../lib/recurrence'
import { RecurrenceDialog, type RecurrenceDraft } from './RecurrenceDialog'
import { TrashIcon } from './icons'

interface Props {
  onEntriesChanged: () => void // 달력을 다시 불러온다
  onClose: () => void
}

/** 반복 창에 띄운 것: 새로 만들기(next 없음) 또는 목록의 한 줄 고치기 */
interface Editing {
  date: string
  item: RecurrenceSummary | null
}

/**
 * 반복 일정 창 (옵션 메뉴 → 반복 일정): 앞으로 남은 반복 일정을 한곳에서 보고 추가·수정·삭제한다.
 * 수정과 삭제는 "다음 일정"부터 적용된다 (지난 일정은 그대로).
 * 닫기: ✕ 버튼, Esc, 창 바깥 클릭
 */
export function RecurrenceListDialog({ onEntriesChanged, onClose }: Props) {
  const [items, setItems] = useState<RecurrenceSummary[] | null>(null) // null = 불러오는 중
  const [editing, setEditing] = useState<Editing | null>(null)
  const [confirmingId, setConfirmingId] = useState<number | null>(null) // 삭제를 한 번 더 묻는 줄
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(
    () =>
      calendarApi
        .listRecurrences()
        .then(setItems)
        .catch((e) => setError(errorMessage(e))),
    [],
  )
  useEffect(() => {
    void load()
  }, [load])

  const dialogOpen = editing !== null
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !dialogOpen) onClose() // 추가·수정 창이 떠 있으면 Esc 는 그 창만 닫는다
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose, dialogOpen])

  function open(next: Editing | null) {
    setError(null)
    setConfirmingId(null)
    setEditing(next)
  }

  /** 저장·삭제 요청 하나를 보내고, 성공하면 창을 닫고 목록과 달력을 새로 불러온다 */
  async function run(request: () => Promise<unknown>) {
    if (saving) return
    setSaving(true)
    setError(null)
    try {
      await request()
      open(null)
      onEntriesChanged()
      await load()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  function apply({ content, color, frequency, count, until }: RecurrenceDraft) {
    if (!editing) return
    const input = { content, color, frequency, count, until }
    const { item, date } = editing
    void run(() => (item ? calendarApi.repeat(item.nextEntryId, input) : calendarApi.createRecurrence({ ...input, startDate: date })))
  }

  const remove = (item: RecurrenceSummary) => void run(() => calendarApi.stopRepeat(item.nextEntryId))

  return (
    <>
      <div className="settings-overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
        <div className="recurrence-list-dialog" role="dialog" aria-modal="true" aria-labelledby="recurrence-list-title">
          <header className="settings-titlebar">
            <span id="recurrence-list-title">반복 일정</span>
            <button className="icon-button" onClick={onClose} aria-label="닫기" title="닫기 (Esc)">
              ✕
            </button>
          </header>

          <div className="settings-content">
            <div className="recurrence-list-header">
              <small>수정과 삭제는 다음 일정부터 적용돼요. 지난 일정은 그대로 남아요.</small>
              <button className="dialog-button primary" onClick={() => open({ date: toIsoDate(new Date()), item: null })}>
                + 추가
              </button>
            </div>

            {error && !editing && (
              <p className="settings-error" role="alert">
                {error}
              </p>
            )}
            {items?.length === 0 && <p className="settings-empty">아직 반복 일정이 없어요.</p>}

            <ul className="recurrence-list">
              {items?.map((item) => (
                <li key={item.id} className="recurrence-item">
                  <RecurrenceText item={item} />
                  {confirmingId === item.id ? (
                    <span className="recurrence-actions">
                      <button className="recurrence-stop" disabled={saving} onClick={() => remove(item)}>
                        모두 삭제
                      </button>
                      <button className="dialog-button" onClick={() => setConfirmingId(null)}>
                        취소
                      </button>
                    </span>
                  ) : (
                    <span className="recurrence-actions">
                      <button className="dialog-button" aria-label={`${item.content} 수정`} onClick={() => open({ date: item.nextDate, item })}>
                        수정
                      </button>
                      <button
                        className="icon-button"
                        aria-label={`${item.content} 삭제`}
                        title="삭제"
                        onClick={() => setConfirmingId(item.id)}
                      >
                        <TrashIcon />
                      </button>
                    </span>
                  )}
                </li>
              ))}
            </ul>
          </div>
        </div>
      </div>

      {editing && (
        <RecurrenceDialog
          date={editing.date}
          onDateChange={editing.item ? undefined : (date) => setEditing({ date, item: null })}
          entryId={editing.item?.nextEntryId ?? null}
          initial={{ content: editing.item?.content ?? '', color: editing.item?.color ?? null, done: false }}
          showDone={false}
          saving={saving}
          error={error}
          onApply={apply}
          onStop={() => editing.item && remove(editing.item)}
          onClose={() => !saving && open(null)}
        />
      )}
    </>
  )
}

/** 내용 + "매주 (금요일) · 무제한 · 다음 2026년 12월 18일" */
function RecurrenceText({ item }: { item: RecurrenceSummary }) {
  const lunar = useLunar(item.frequency === 'LUNAR_YEARLY' ? item.anchorDate : null)
  return (
    <span className="recurrence-text">
      <span style={item.color ? { color: item.color } : undefined}>{item.content}</span>
      <small>
        {frequencyLabel(item.frequency, item.anchorDate, lunar)} · {item.until ? `${formatKoreanDate(item.until)}까지` : '무제한'} · 다음{' '}
        {formatKoreanDate(item.nextDate)}
      </small>
    </span>
  )
}
