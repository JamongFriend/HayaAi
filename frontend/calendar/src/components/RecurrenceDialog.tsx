import { useEffect, useState, type FormEvent } from 'react'
import { calendarApi, type Recurrence, type RecurrenceFrequency, type RecurrenceInput } from '../api/calendarApi'
import { addMonths, formatKoreanDate, parseIsoDate, toIsoDate } from '../lib/dates'
import { FREQUENCIES, frequencyLabel, useLunar } from '../lib/recurrence'
import { ColorSection } from './ColorPicker'
import { TrashIcon } from './icons'
import { ColorChip, PopoverRow, SettingRow } from './settingsParts'

/** 서버 CalendarEntry.MAX_CONTENT_LENGTH 와 같은 값 */
const MAX_CONTENT_LENGTH = 255

/** 서버 Recurrence.MAX_COUNT 와 같은 값 */
const MAX_COUNT = 1000

type EndKind = 'NEVER' | 'COUNT' | 'UNTIL'

/** 반복 창에서 정한 값. 완료는 그날에만, 나머지는 그날과 이후 항목 모두에 적용된다 */
export interface RecurrenceDraft extends RecurrenceInput {
  done: boolean
}

interface Props {
  date: string // yyyy-MM-dd, 반복이 시작하는 날 (수정이면 바꾸기 시작하는 날)
  onDateChange?: (date: string) => void // 있으면 시작 날짜를 고를 수 있다 (반복 일정 창의 추가)
  entryId: number | null // 이미 반복 중인 항목의 id. 새로 거는 것이면 null
  initial: { content: string; done: boolean; color: string | null }
  showDone?: boolean // 완료 표시를 보일지
  saving: boolean
  error: string | null
  onApply: (draft: RecurrenceDraft) => void
  onStop: () => void
  onClose: () => void
}

/**
 * 반복 창. 편집 팝업의 반복 버튼과 옵션 메뉴의 반복 일정 창이 쓴다. 항목에 반복을 걸거나, 이미 반복 중이면 그날부터 이후를 모두 바꾼다.
 * 하루만 고치거나 지우는 것은 편집 팝업에서 보통 항목처럼 한다.
 */
export function RecurrenceDialog(props: Props) {
  const { date, onDateChange, entryId, initial, showDone = true, saving, error, onApply, onStop, onClose } = props
  const [content, setContent] = useState(initial.content)
  const [done, setDone] = useState(initial.done)
  const [color, setColor] = useState(initial.color)
  const [frequency, setFrequency] = useState<RecurrenceFrequency>('WEEKLY')
  const [endKind, setEndKind] = useState<EndKind>('NEVER')
  const [count, setCount] = useState('10')
  const [until, setUntil] = useState(() => toIsoDate(addMonths(parseIsoDate(date), 1)))

  const [current, setCurrent] = useState<Recurrence | null>(null) // 지금 걸려 있는 반복
  const [loadFailed, setLoadFailed] = useState(false)
  const loading = entryId !== null && current === null && !loadFailed

  useEffect(() => {
    if (entryId === null) return
    let stale = false // 응답 전에 창을 닫았으면 무시
    calendarApi
      .getRecurrence(entryId)
      .then((r) => {
        if (stale) return
        setCurrent(r)
        setFrequency(r.frequency)
        if (r.until) {
          setEndKind('UNTIL')
          setUntil(r.until)
        }
      })
      .catch(() => !stale && setLoadFailed(true))
    return () => {
      stale = true
    }
  }, [entryId])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !e.isComposing) onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  // 지금 주기의 이름은 반복의 기준일로 쓴다: 매월 31일 반복을 2월 28일에 열어도 "31일"
  const lunar = useLunar(current?.frequency === 'LUNAR_YEARLY' ? current.anchorDate : date)
  const labelOf = (f: RecurrenceFrequency) => frequencyLabel(f, f === current?.frequency ? current.anchorDate : date, lunar)

  const [today] = useState(() => toIsoDate(new Date()))
  const countNumber = Number(count)
  const valid =
    content.trim() !== '' &&
    (!onDateChange || date >= today) && // 날짜를 지우면 빈 값('')
    (endKind !== 'COUNT' || (Number.isInteger(countNumber) && countNumber >= 1 && countNumber <= MAX_COUNT)) &&
    (endKind !== 'UNTIL' || until >= date) // 빈 값('')도 여기서 걸린다

  function submit(e: FormEvent) {
    e.preventDefault()
    if (!valid || saving || loading || loadFailed) return
    onApply({
      content: content.trim(),
      done,
      color,
      frequency,
      count: endKind === 'COUNT' ? countNumber : null,
      until: endKind === 'UNTIL' ? until : null,
    })
  }

  return (
    <div className="settings-overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <form className="recurrence-dialog" role="dialog" aria-modal="true" aria-labelledby="recurrence-title" onSubmit={submit}>
        <header className="settings-titlebar">
          <span id="recurrence-title">
            {entryId === null ? '반복 추가' : '반복 수정'}
            {!onDateChange && ` · ${formatKoreanDate(date)}`}
          </span>
          <button type="button" className="icon-button" onClick={onClose} aria-label="닫기" title="닫기 (Esc)">
            ✕
          </button>
        </header>

        <div className="recurrence-body">
          <div className="settings-section">
            <input
              className="recurrence-content"
              value={content}
              style={color ? { color } : undefined}
              maxLength={MAX_CONTENT_LENGTH}
              autoFocus
              placeholder="내용 (예: 알바 (17:30 - 20:30))"
              aria-label="내용"
              onChange={(e) => setContent(e.target.value)}
            />
            {showDone && (
              <SettingRow label="완료 표시" hint="이날에만 적용돼요">
                <input type="checkbox" checked={done} onChange={(e) => setDone(e.target.checked)} />
              </SettingRow>
            )}
            <PopoverRow label="글자 색상" button={<ColorChip color={color} />}>
              {(close) => (
                <ColorSection
                  title="글자 색상"
                  target="text"
                  selected={color}
                  onPick={(c) => {
                    setColor(c)
                    close()
                  }}
                  onLive={setColor}
                />
              )}
            </PopoverRow>
          </div>

          <div className="settings-section">
            {onDateChange && (
              <SettingRow label="시작 날짜" hint="요일과 날짜가 여기서 정해져요">
                <input type="date" min={today} value={date} onChange={(e) => onDateChange(e.target.value)} />
              </SettingRow>
            )}
            <SettingRow label="주기">
              <select value={frequency} disabled={loading} onChange={(e) => setFrequency(e.target.value as RecurrenceFrequency)}>
                {FREQUENCIES.map((f) => (
                  <option key={f} value={f}>
                    {labelOf(f)}
                  </option>
                ))}
              </select>
            </SettingRow>
            <SettingRow label="종료">
              <select value={endKind} disabled={loading} onChange={(e) => setEndKind(e.target.value as EndKind)}>
                <option value="NEVER">무제한</option>
                <option value="COUNT">횟수</option>
                <option value="UNTIL">날짜까지</option>
              </select>
            </SettingRow>
            {endKind === 'COUNT' && (
              <SettingRow label="반복 횟수" hint="이날을 포함해서 세요">
                <input type="number" min={1} max={MAX_COUNT} value={count} onChange={(e) => setCount(e.target.value)} />
              </SettingRow>
            )}
            {endKind === 'UNTIL' && (
              <SettingRow label="마지막 날짜">
                <input type="date" min={date} value={until} onChange={(e) => setUntil(e.target.value)} />
              </SettingRow>
            )}
          </div>

          {entryId !== null && <p className="recurrence-note">이날과 이후의 반복 일정이 모두 바뀌어요. 지난 일정은 그대로예요.</p>}
          {(error ?? loadFailed) && (
            <p className="settings-error" role="alert">
              {error ?? '반복 정보를 불러오지 못했어요. 창을 닫고 다시 열어 주세요.'}
            </p>
          )}
        </div>

        <footer className="recurrence-footer">
          {entryId !== null && (
            <button type="button" className="recurrence-stop" disabled={saving} onClick={onStop} title="이날과 이후의 반복 일정을 모두 지워요">
              <TrashIcon /> 이날부터 모두 삭제
            </button>
          )}
          <button type="button" className="dialog-button" onClick={onClose}>
            취소
          </button>
          <button type="submit" className="dialog-button primary" disabled={!valid || saving || loading || loadFailed}>
            적용
          </button>
        </footer>
      </form>
    </div>
  )
}
