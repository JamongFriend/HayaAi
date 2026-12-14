import { useEffect, useLayoutEffect, useRef, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'

const MARGIN = 8

interface Props {
  anchor: DOMRect // 누른 버튼의 화면 위치
  label: string
  onClose: () => void
  children: ReactNode
}

/**
 * 버튼 아래에 뜨는 작은 창 (설정 창의 글꼴·색 고르기). 바깥을 누르거나 Esc 로 닫는다.
 * 스크롤되는 설정 내용 안에서 잘리지 않게 body 에 바로 그린다 (portal).
 */
export function Popover({ anchor, label, onClose, children }: Props) {
  const ref = useRef<HTMLDivElement>(null)
  const [position, setPosition] = useState({ left: anchor.left, top: anchor.bottom + 4 })

  // 실제 크기를 잰 뒤, 화면에 보이기 전에 화면 안쪽으로 당긴다. 오른쪽 끝은 버튼에 맞춘다
  useLayoutEffect(() => {
    const box = ref.current?.getBoundingClientRect()
    if (!box) return
    setPosition({
      left: Math.max(MARGIN, Math.min(anchor.right - box.width, window.innerWidth - box.width - MARGIN)),
      top: Math.max(MARGIN, Math.min(anchor.bottom + 4, window.innerHeight - box.height - MARGIN)),
    })
  }, [anchor])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== 'Escape') return
      e.stopPropagation() // 설정 창까지 닫히지 않게 먼저(capture) 받는다
      onClose()
    }
    window.addEventListener('keydown', onKey, true)
    return () => window.removeEventListener('keydown', onKey, true)
  }, [onClose])

  return createPortal(
    <>
      <div className="popover-backdrop" onMouseDown={onClose} />
      <div ref={ref} className="popover" style={position} role="dialog" aria-label={label}>
        {children}
      </div>
    </>,
    document.body,
  )
}
