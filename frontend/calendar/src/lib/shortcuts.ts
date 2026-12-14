import { useEffect, useRef } from 'react'
import type { Shortcut } from '../api/calendarApi'

/**
 * 누른 키 → 서버 형식 ("Ctrl+Alt+F"). 단축키로 쓸 수 없는 조합이면 null (서버 ShortcutOptions 규칙과 같게).
 * 글자(e.key) 대신 자판 위치(e.code)를 본다 → 한글 입력 상태에서도 F 자리를 누르면 F 다.
 */
export function keysOf(e: KeyboardEvent): string | null {
  if (!e.ctrlKey && !e.altKey) return null
  const key = /^(?:Key([A-Z])|Digit([0-9])|(F(?:[1-9]|1[0-2])))$/.exec(e.code)
  if (!key) return null
  return [e.ctrlKey && 'Ctrl', e.altKey && 'Alt', e.shiftKey && 'Shift', key[1] ?? key[2] ?? key[3]].filter(Boolean).join('+')
}

/** 단축키가 켜져 있는 동안 누르면 action 을 부른다. 이 화면(창)이 앞에 있을 때만 동작한다 */
export function useShortcut({ enabled, keys }: Shortcut, action: () => void) {
  // 늘 최신 action 을 부르되, 그릴 때마다 리스너를 다시 붙이지 않게
  const latest = useRef(action)
  useEffect(() => {
    latest.current = action
  })

  useEffect(() => {
    if (!enabled) return
    const onKey = (e: KeyboardEvent) => {
      if (e.repeat || keysOf(e) !== keys) return
      e.preventDefault()
      latest.current()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [enabled, keys])
}
