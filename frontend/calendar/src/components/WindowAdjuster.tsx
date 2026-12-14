import { useEffect } from 'react'
import { desktop, type ResizeDirection } from '../lib/desktop'

const DIRECTIONS: ResizeDirection[] = ['North', 'South', 'East', 'West', 'NorthEast', 'NorthWest', 'SouthEast', 'SouthWest']

/**
 * 창 위치·크기 바꾸기 (옵션 메뉴 → 창 위치·크기, 데스크톱 창에서만).
 * 창 전체를 덮어서 어디를 끌어도 창이 움직이고, 가장자리를 끌면 크기가 바뀐다. [완료] 나 Esc 로 끝낸다.
 *
 * 늘 움직일 수 있게 두지 않고 따로 켜는 이유: 테두리가 없는 창이라 날짜를 누르다가 창이 밀리기 쉽다.
 */
export function WindowAdjuster({ onClose }: { onClose: () => void }) {
  useEffect(() => {
    void desktop.setAdjusting(true)
    return () => void desktop.setAdjusting(false)
  }, [])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="window-adjuster" onMouseDown={(e) => e.button === 0 && void desktop.startMoving()}>
      {DIRECTIONS.map((direction) => (
        <div
          key={direction}
          className={`window-edge ${direction}`}
          onMouseDown={(e) => {
            e.stopPropagation() // 창 이동이 함께 시작되지 않게
            if (e.button === 0) void desktop.startResizing(direction)
          }}
        />
      ))}
      <div className="window-adjuster-card" role="dialog" aria-label="창 위치·크기">
        <p>
          아무 곳이나 끌어서 옮기고,
          <br />
          가장자리를 끌어서 크기를 바꾸세요
        </p>
        <button className="dialog-button primary" autoFocus onMouseDown={(e) => e.stopPropagation()} onClick={onClose}>
          완료
        </button>
      </div>
    </div>
  )
}
