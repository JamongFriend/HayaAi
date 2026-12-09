import { useEffect, useRef, useState } from 'react'

interface Props {
  initialValue?: string
  placeholder?: string
  /** Enter 로 제출. true 를 돌려주면 입력창을 비우고 계속 연다 (연속 입력) */
  onSubmit: (text: string) => Promise<boolean> | boolean
  onClose: () => void
}

/**
 * 날짜 칸 / 항목 안에서 쓰는 한 줄 입력창.
 * - Enter: 저장, Esc: 닫기, 포커스를 잃으면: 내용이 있으면 저장하고 닫기
 * - 한글 IME 조합 중의 Enter 는 무시한다 (안 그러면 마지막 글자가 한 번 더 저장되는 버그가 생긴다)
 */
export function InlineInput({ initialValue = '', placeholder, onSubmit, onClose }: Props) {
  const [value, setValue] = useState(initialValue)
  const [busy, setBusy] = useState(false)
  const inputRef = useRef<HTMLInputElement>(null)

  useEffect(() => {
    inputRef.current?.focus()
    inputRef.current?.select()
  }, [])

  async function submit(closeAfter: boolean) {
    const text = value.trim()
    if (!text || busy) {
      if (closeAfter || !text) onClose()
      return
    }
    setBusy(true)
    try {
      const keepOpen = await onSubmit(text)
      if (keepOpen && !closeAfter) {
        setValue('')
      } else {
        onClose()
      }
    } finally {
      setBusy(false)
    }
  }

  return (
    <input
      ref={inputRef}
      className="inline-input"
      value={value}
      placeholder={placeholder}
      disabled={busy}
      onChange={(e) => setValue(e.target.value)}
      onKeyDown={(e) => {
        if (e.nativeEvent.isComposing) return // 한글 조합 중
        if (e.key === 'Enter') void submit(false)
        if (e.key === 'Escape') onClose()
      }}
      onBlur={() => void submit(true)}
      onDoubleClick={(e) => e.stopPropagation()}
    />
  )
}
