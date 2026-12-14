import { useLayoutEffect, useRef, useState, type ClipboardEvent, type KeyboardEvent, type MouseEvent, type ReactNode } from 'react'
import type { CalendarEntry, Day, DayInput, RecurrenceInput, Shortcut } from '../api/calendarApi'
import { formatKoreanDate } from '../lib/dates'
import { isRecurring, recurringFirst } from '../lib/entries'
import { useShortcut } from '../lib/shortcuts'
import { ColorPicker } from './ColorPicker'
import { AlarmIcon, ColorIcon, CountdownIcon, DoneIcon, HistoryIcon, RepeatIcon } from './icons'
import { RecurrenceDialog, type RecurrenceDraft } from './RecurrenceDialog'

/** 서버 CalendarEntry.MAX_CONTENT_LENGTH 와 같은 값. 입력 단계에서 미리 막는다 */
const MAX_CONTENT_LENGTH = 255

/** 팝업 기본 크기 (오른쪽 아래 모서리로 늘릴 수 있다). 화면 밖으로 나가지 않게 위치를 계산할 때 쓴다 */
const WIDTH = 300
const HEIGHT = 260
const MARGIN = 8

/** 색 고르기 패널 크기 (위치 계산용, index.css 의 .color-picker 와 같게) */
const PICKER_WIDTH = 252
const PICKER_HEIGHT = 360

/**
 * 편집 중인 한 줄. 줄 = 항목 하나.
 * key 는 React 가 줄을 구분하는 값: 기존 항목은 id 로, 새 줄은 임시 값으로 만든다
 * (id 를 key 로만 쓰면 새 줄이 여러 개일 때 구분이 안 된다)
 */
interface Line {
  key: string
  id: number | null
  content: string
  done: boolean
  color: string | null // 글자색, 기본색이면 null
  recurring: boolean // 반복 항목. 늘 보통 줄보다 위에 있다
}

let tempKey = 0
const newLine = (content = '', color: string | null = null): Line => ({
  key: `new-${tempKey++}`,
  id: null,
  content,
  done: false,
  color,
  recurring: false,
})

function toLines(entries: CalendarEntry[]): Line[] {
  if (entries.length === 0) return [newLine()] // 빈 날은 1번 줄부터 바로 쓸 수 있게
  return recurringFirst(entries).map((e) => ({
    key: `id-${e.id}`,
    id: e.id,
    content: e.content,
    done: e.done,
    color: e.color,
    recurring: isRecurring(e),
  }))
}

/** 서버로 보낼 하루. 빈 줄은 버린다 → 기존 항목의 줄을 비우면 그 항목은 삭제된다 */
function toRequest(backgroundColor: string | null, lines: Line[]): DayInput {
  return {
    backgroundColor,
    entries: lines
      .filter((l) => l.content.trim() !== '')
      .map((l) => ({ id: l.id, content: l.content.trim(), done: l.done, color: l.color })),
  }
}

/** 반복 줄(index)을 kept 로 바꾸고, 새 줄들은 반복 줄 묶음 바로 아래에 넣는다 */
function insertBelowPinned(lines: Line[], index: number, kept: Line, added: Line[]): Line[] {
  const pinned = lines.filter((l) => l.recurring).length
  const next = lines.map((l, i) => (i === index ? kept : l))
  return [...next.slice(0, pinned), ...added, ...next.slice(pinned)]
}

interface Props {
  date: string // yyyy-MM-dd
  entries: CalendarEntry[] // 팝업을 연 순간의 그날 목록
  backgroundColor: string | null // 팝업을 연 순간의 날짜 칸 배경색
  anchor: DOMRect // 더블클릭한 날짜 칸의 화면 위치
  saveShortcut: Shortcut // 저장하고 닫기 (설정 > 고급 > 단축키)
  checkbox: boolean // 줄마다 완료 체크박스를 보일지 (설정 > 셀 > 표시)
  error: string | null
  onSave: (input: DayInput) => Promise<Day | null> // 저장된 하루, 실패하면 null
  onSaveRecurrence: (id: number, input: RecurrenceInput | null) => Promise<boolean> // null = 그날부터 끝내기
  onClose: () => void
}

/**
 * 날짜 칸 위에 뜨는 하루 목록 편집 팝업. 메모장처럼 여러 줄을 쓰고, 한 줄이 항목 하나다.
 *
 * - Enter: 새 줄 (커서 뒤의 글자는 새 줄로 넘어간다)
 * - 줄 맨 앞에서 Backspace: 윗줄과 합친다 (아랫줄 항목은 삭제됨)
 * - 줄 맨 끝에서 Delete: 아랫줄을 끌어와 합친다
 * - ↑ ↓: 줄 이동, 여러 줄 붙여넣기: 줄마다 나눈다
 * - 반복 항목은 맨 위에 모여 있고 아래에 구분선이 있다. 여기서 고치거나 지우면 그날만 바뀐다 (이후 모두는 반복 버튼)
 * - 하단 도구는 커서가 있는 줄에 적용된다 (색 패널의 배경색만 날짜 칸에 적용)
 * - ✓ 버튼, Esc, 바깥 클릭 모두 "저장하고 닫기" (실수로 닫아도 쓴 내용이 사라지지 않게)
 *
 * 텍스트 상자(textarea) 하나가 아니라 줄마다 입력칸을 둔 이유:
 * 줄마다 완료(취소선)·색상을 다르게 보여 주고, 줄과 서버 항목 id 를 1:1 로 이어 두기 위해서다.
 */
export function DayEditor({ date, entries, backgroundColor, anchor, checkbox, saveShortcut, error, onSave, onSaveRecurrence, onClose }: Props) {
  const [lines, setLines] = useState<Line[]>(() => toLines(entries))
  const [background, setBackground] = useState(backgroundColor)
  const [savedRequest, setSavedRequest] = useState(() => JSON.stringify(toRequest(backgroundColor, toLines(entries))))
  const [picker, setPicker] = useState<{ left: number; top: number } | null>(null) // 색 패널 위치, 닫혀 있으면 null
  const toolbar = useRef<HTMLElement>(null)
  const [current, setCurrent] = useState(0) // 커서가 있는 줄 (하단 도구 대상)
  const [saving, setSaving] = useState(false)
  const [recurrenceOpen, setRecurrenceOpen] = useState(false)
  const pinnedCount = lines.filter((l) => l.recurring).length // 위에 고정된 반복 줄 수 = 보통 줄이 시작하는 번호

  // 팝업 위치: 날짜 칸의 왼쪽 위에 맞추되, 화면 밖으로 나가면 안쪽으로 당긴다
  const [position] = useState(() => ({
    left: Math.max(MARGIN, Math.min(anchor.left, window.innerWidth - WIDTH - MARGIN)),
    top: Math.max(MARGIN, Math.min(anchor.top, window.innerHeight - HEIGHT - MARGIN)),
  }))

  const inputs = useRef<(HTMLInputElement | null)[]>([])
  // 줄을 나누거나 합친 뒤에는 새 입력칸이 그려진 다음에 커서를 옮겨야 한다 → 렌더 직후(useLayoutEffect)에 처리
  // 처음 열 때는 마지막 줄 끝에 커서를 둔다 (바로 이어 쓰기)
  const pendingFocus = useRef<{ index: number; caret: number } | null>({
    index: Math.max(entries.length - 1, 0),
    caret: lines.at(-1)?.content.length ?? 0,
  })

  useLayoutEffect(() => {
    const target = pendingFocus.current
    if (!target) return
    pendingFocus.current = null
    focusLine(target.index, target.caret)
  })

  function focusLine(index: number, caret: number) {
    const input = inputs.current[index]
    if (!input) return
    input.focus()
    input.setSelectionRange(caret, caret)
  }

  function updateLine(index: number, patch: Partial<Line>) {
    setLines((prev) => prev.map((l, i) => (i === index ? { ...l, ...patch } : l)))
  }

  function handleKeyDown(e: KeyboardEvent<HTMLInputElement>, index: number) {
    if (e.nativeEvent.isComposing) return // 한글 조합 중의 Enter/Backspace 는 IME 에 맡긴다
    const start = e.currentTarget.selectionStart ?? 0
    const end = e.currentTarget.selectionEnd ?? 0
    const line = lines[index]

    switch (e.key) {
      case 'Enter': {
        e.preventDefault()
        if (line.recurring) {
          // 새 줄은 보통 항목이라 반복 줄 사이에 낄 수 없다 → 구분선 바로 아래에 만든다
          const atStart = start === 0 && end === 0
          const rest = atStart ? '' : line.content.slice(end)
          const kept = { ...line, content: atStart ? line.content : line.content.slice(0, start) }
          setLines((prev) => insertBelowPinned(prev, index, kept, [newLine(rest, rest ? line.color : null)]))
          pendingFocus.current = { index: pinnedCount, caret: 0 }
        } else if (start === 0 && end === 0 && line.content !== '') {
          // 줄 맨 앞에서 Enter: 위에 빈 줄을 끼운다 (지금 줄의 항목·완료 상태는 그대로 아래로 내려간다)
          setLines((prev) => [...prev.slice(0, index), newLine(), ...prev.slice(index)])
          pendingFocus.current = { index, caret: 0 }
        } else {
          // 커서 위치에서 줄을 나눈다. 앞부분은 지금 항목, 뒷부분은 새 항목
          setLines((prev) => [
            ...prev.slice(0, index),
            { ...line, content: line.content.slice(0, start) },
            newLine(line.content.slice(end), line.color),
            ...prev.slice(index + 1),
          ])
          pendingFocus.current = { index: index + 1, caret: 0 }
        }
        break
      }
      case 'Backspace': {
        if (start !== 0 || end !== 0 || index === 0) return
        e.preventDefault()
        const above = lines[index - 1]
        if (line.content !== '' && above.content !== '' && above.recurring !== line.recurring) return // 구분선을 넘어 합치지 않는다
        if (above.content === '') {
          // 윗줄이 비어 있으면 윗줄만 없앤다 (지금 줄의 항목을 살린다)
          setLines((prev) => prev.filter((_, i) => i !== index - 1))
          pendingFocus.current = { index: index - 1, caret: 0 }
        } else {
          // 윗줄 끝에 지금 줄을 붙인다. 지금 줄의 항목은 저장할 때 삭제된다
          setLines((prev) => [
            ...prev.slice(0, index - 1),
            { ...above, content: above.content + line.content },
            ...prev.slice(index + 1),
          ])
          pendingFocus.current = { index: index - 1, caret: above.content.length }
        }
        break
      }
      case 'Delete': {
        if (start !== line.content.length || end !== start || index === lines.length - 1) return
        e.preventDefault()
        const below = lines[index + 1]
        if (line.content !== '' && below.content !== '' && below.recurring !== line.recurring) return
        if (line.content === '') {
          setLines((prev) => prev.filter((_, i) => i !== index))
          pendingFocus.current = { index, caret: 0 }
        } else {
          setLines((prev) => [
            ...prev.slice(0, index),
            { ...line, content: line.content + below.content },
            ...prev.slice(index + 2),
          ])
          pendingFocus.current = { index, caret: start }
        }
        break
      }
      case 'ArrowUp':
        if (index > 0) {
          e.preventDefault()
          focusLine(index - 1, Math.min(start, lines[index - 1].content.length))
        }
        break
      case 'ArrowDown':
        if (index < lines.length - 1) {
          e.preventDefault()
          focusLine(index + 1, Math.min(start, lines[index + 1].content.length))
        }
        break
      case 'Escape':
        e.preventDefault()
        if (picker) setPicker(null) // 색 패널이 열려 있으면 패널만 닫는다
        else void saveAndClose()
        break
    }
  }

  /** 여러 줄을 붙여넣으면 줄마다 항목으로 나눈다 (한 줄짜리는 브라우저 기본 동작) */
  function handlePaste(e: ClipboardEvent<HTMLInputElement>, index: number) {
    const parts = e.clipboardData.getData('text').split(/\r?\n/)
    if (parts.length < 2) return
    e.preventDefault()
    const start = e.currentTarget.selectionStart ?? 0
    const end = e.currentTarget.selectionEnd ?? 0
    const line = lines[index]
    const last = parts[parts.length - 1]
    if (line.recurring) {
      const kept = { ...line, content: line.content.slice(0, start) + parts[0] }
      const added = [...parts.slice(1, -1), last + line.content.slice(end)].map((p) => newLine(p))
      setLines((prev) => insertBelowPinned(prev, index, kept, added))
      pendingFocus.current = { index: pinnedCount + added.length - 1, caret: last.length }
      return
    }
    setLines((prev) => [
      ...prev.slice(0, index),
      { ...line, content: line.content.slice(0, start) + parts[0] },
      ...parts.slice(1, -1).map((p) => newLine(p)),
      newLine(last + line.content.slice(end)),
      ...prev.slice(index + 1),
    ])
    pendingFocus.current = { index: index + parts.length - 1, caret: last.length }
  }

  function toggleDone() {
    if (current < lines.length) updateLine(current, { done: !lines[current].done })
  }

  /** 색 패널 열기/닫기. 하단 도구줄 바로 아래에 띄우고, 화면 아래가 모자라면 팝업 위쪽으로 올린다 */
  function togglePicker() {
    if (picker) {
      setPicker(null)
      return
    }
    const bar = toolbar.current?.getBoundingClientRect()
    if (!bar) return
    const below = bar.bottom + 4
    const top = below + PICKER_HEIGHT <= window.innerHeight - MARGIN ? below : bar.top - PICKER_HEIGHT - 4
    setPicker({
      left: Math.max(MARGIN, Math.min(bar.left, window.innerWidth - PICKER_WIDTH - MARGIN)),
      top: Math.max(MARGIN, top),
    })
  }

  async function saveAndClose() {
    if (saving || recurrenceOpen) return
    const request = toRequest(background, lines)
    if (JSON.stringify(request) === savedRequest) {
      onClose() // 바뀐 게 없으면 요청을 보내지 않는다
      return
    }
    setSaving(true)
    const saved = await onSave(request)
    setSaving(false)
    if (saved) onClose() // 실패하면 열어 둔다 (쓴 내용 보존, 오류는 팝업 안에 표시)
  }

  /**
   * 반복 적용: 하루를 먼저 저장해서 새 줄에도 서버 id 를 만든 뒤, 그 항목에 반복을 건다.
   * 하루 저장은 됐는데 반복이 실패하면 저장된 상태로 줄을 맞춰 둔다 → 다시 눌러도 같은 줄이 두 번 저장되지 않는다.
   */
  async function applyRecurrence({ done, ...input }: RecurrenceDraft) {
    if (saving) return
    const next = lines.map((l, i) => (i === current ? { ...l, content: input.content, color: input.color, done } : l))
    // 빈 줄은 저장되지 않으므로, 저장된 목록에서의 위치는 앞쪽의 빈 줄을 빼고 센다
    const savedIndex = next.slice(0, current).filter((l) => l.content.trim() !== '').length
    setSaving(true)
    const saved = await onSave(toRequest(background, next))
    if (!saved) {
      setLines(next)
      setSaving(false)
      return
    }
    const target = saved.entries[savedIndex]
    const ok = await onSaveRecurrence(target.id, input)
    setSaving(false)
    if (ok) {
      onClose()
      return
    }
    const savedLines = toLines(saved.entries)
    setLines(savedLines)
    setCurrent(savedLines.findIndex((l) => l.id === target.id))
    setSavedRequest(JSON.stringify(toRequest(background, savedLines)))
  }

  /** 이날부터 반복 끝내기: 반복 항목을 지운 뒤, 함께 고치던 나머지 줄을 저장한다 */
  async function stopRecurrence() {
    const id = lines[current]?.id
    if (saving || id == null) return
    setSaving(true)
    const stopped = await onSaveRecurrence(id, null)
    if (!stopped) {
      setSaving(false)
      return
    }
    const rest = lines.filter((l) => l.id !== id)
    const saved = await onSave(toRequest(background, rest))
    setSaving(false)
    if (saved) {
      onClose()
      return
    }
    setLines(rest.length > 0 ? rest : [newLine()])
    setCurrent(0)
    setRecurrenceOpen(false)
  }

  /** 저장 중에는 닫지 않는다 (끝난 뒤의 처리가 이 창의 상태를 쓴다). 닫으면 쓰던 줄로 커서를 돌려준다 */
  function closeRecurrence() {
    if (saving) return
    setRecurrenceOpen(false)
    pendingFocus.current = { index: current, caret: lines[current].content.length }
  }

  useShortcut(saveShortcut, () => void saveAndClose())

  /** 줄 아래 빈 곳을 누르면 마지막 줄 끝으로 커서를 보낸다 (메모장처럼) */
  function focusLastLine(e: MouseEvent) {
    if (e.target !== e.currentTarget) return
    e.preventDefault()
    const last = lines.length - 1
    focusLine(last, lines[last].content.length)
  }

  return (
    <>
      {/* 팝업 바깥을 누르면 저장하고 닫는다 */}
      <div className="editor-backdrop" onMouseDown={() => void saveAndClose()} />

      <div className="day-editor" style={position} role="dialog" aria-label={`${formatKoreanDate(date)} 목록 편집`}>
        <header className="day-editor-header">
          {/* 날짜 앞 막대는 날짜 칸 배경색을 미리 보여 준다 */}
          <span className="day-editor-date" style={background ? { borderLeftColor: background } : undefined}>
            {formatKoreanDate(date)}
          </span>
          <button
            className="day-editor-save"
            onClick={() => void saveAndClose()}
            disabled={saving}
            title="저장하고 닫기 (Esc, 바깥 클릭도 저장)"
            aria-label="저장하고 닫기"
          >
            ✓
          </button>
        </header>

        <ol className="day-editor-lines" onMouseDown={focusLastLine}>
          {lines.map((line, i) => (
            <li
              key={line.key}
              className={`day-editor-line${line.done ? ' done' : ''}${i === pinnedCount - 1 ? ' divided' : ''}`}
            >
              {checkbox && (
                <input
                  type="checkbox"
                  className="entry-check"
                  checked={line.done}
                  disabled={saving}
                  aria-label={`${i + 1}번 줄 완료`}
                  onMouseDown={(e) => e.preventDefault()} // 쓰던 줄의 커서를 빼앗지 않게 (ToolButton 과 같은 이유)
                  onChange={() => updateLine(i, { done: !line.done })}
                />
              )}
              {/* 반복 줄은 번호가 없고, 번호는 그 아래부터 1번 */}
              {!line.recurring && <span className="entry-number">{i - pinnedCount + 1}.</span>}
              <input
                ref={(el) => {
                  inputs.current[i] = el
                }}
                value={line.content}
                style={line.color ? { color: line.color } : undefined}
                maxLength={MAX_CONTENT_LENGTH}
                disabled={saving}
                aria-label={`${i + 1}번 줄`}
                onChange={(e) => updateLine(i, { content: e.target.value })}
                onFocus={() => setCurrent(i)}
                onKeyDown={(e) => handleKeyDown(e, i)}
                onPaste={(e) => handlePaste(e, i)}
              />
            </li>
          ))}
        </ol>

        {error && (
          <p className="day-editor-error" role="alert">
            {error}
          </p>
        )}

        <footer className="day-editor-tools" ref={toolbar}>
          <ToolButton label="완료 표시" active={lines[current]?.done} onClick={toggleDone}>
            <DoneIcon />
          </ToolButton>
          <ToolButton label="글자색·배경색" active={picker !== null} onClick={togglePicker}>
            <ColorIcon />
          </ToolButton>
          <ToolButton label={lines[current]?.recurring ? '반복 수정' : '반복'} active={lines[current]?.recurring} onClick={() => setRecurrenceOpen(true)}>
            <RepeatIcon />
          </ToolButton>
          <ToolButton label="알림 (준비 중)">
            <AlarmIcon />
          </ToolButton>
          <ToolButton label="카운트다운 (준비 중)">
            <CountdownIcon />
          </ToolButton>
          <ToolButton label="기록 확인 (준비 중)">
            <HistoryIcon />
          </ToolButton>
        </footer>
      </div>

      {picker && (
        <ColorPicker
          position={picker}
          textColor={lines[current]?.color ?? null}
          backgroundColor={background}
          onText={(color) => current < lines.length && updateLine(current, { color })}
          onBackground={setBackground}
          onClose={() => setPicker(null)}
        />
      )}

      {recurrenceOpen && lines[current] && (
        <RecurrenceDialog
          date={date}
          entryId={lines[current].recurring ? lines[current].id : null}
          initial={lines[current]}
          saving={saving}
          error={error}
          onApply={(draft) => void applyRecurrence(draft)}
          onStop={() => void stopRecurrence()}
          onClose={closeRecurrence}
        />
      )}
    </>
  )
}

interface ToolButtonProps {
  label: string
  active?: boolean
  onClick?: () => void // 없으면 아직 준비 중인 도구 (비활성)
  children: ReactNode
}

/**
 * 하단 도구 버튼. 누를 때 입력칸의 포커스를 빼앗지 않는다(onMouseDown preventDefault)
 * → 커서가 있던 줄이 그대로 "도구를 적용할 줄"로 남는다.
 */
function ToolButton({ label, active = false, onClick, children }: ToolButtonProps) {
  return (
    <button
      className={`tool-button${active ? ' active' : ''}`}
      title={label}
      aria-label={label}
      aria-pressed={onClick ? active : undefined}
      disabled={!onClick}
      onMouseDown={(e) => e.preventDefault()}
      onClick={onClick}
    >
      {children}
    </button>
  )
}
