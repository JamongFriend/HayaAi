import { useState } from 'react'
import { loadRecentColors, PALETTE, rememberColor, type ColorTarget } from '../lib/colors'

interface Props {
  textColor: string | null // 커서가 있는 줄의 글자색 (선택 표시용)
  backgroundColor: string | null // 날짜 칸 배경색
  position: { left: number; top: number }
  onText: (color: string | null) => void
  onBackground: (color: string | null) => void
  onClose: () => void
}

/**
 * 색 고르기 패널: 위는 글자색(커서가 있는 줄), 아래는 배경색(날짜 칸).
 * 각 구역 = 최근 사용 + 팔레트 24칸 (없음 / 22색 / 직접 고르기).
 *
 * 모든 버튼은 onMouseDown 에서 preventDefault → 편집 중인 줄의 입력 포커스를 빼앗지 않는다.
 * 팔레트 색을 누르면 바로 적용하고 닫는다 (한 번 클릭으로 끝).
 */
export function ColorPicker({ textColor, backgroundColor, position, onText, onBackground, onClose }: Props) {
  return (
    <>
      {/* 패널 바깥(편집기 위 포함)을 누르면 패널만 닫는다. 편집기는 그대로 */}
      <div className="picker-backdrop" onMouseDown={(e) => { e.preventDefault(); onClose() }} />
      <div className="color-picker" style={position} role="dialog" aria-label="색상">
        <ColorSection
          title="텍스트 색상"
          target="text"
          selected={textColor}
          onPick={(c) => { onText(c); onClose() }}
          onLive={onText}
        />
        <hr />
        <ColorSection
          title="배경 색상"
          target="background"
          selected={backgroundColor}
          onPick={(c) => { onBackground(c); onClose() }}
          onLive={onBackground}
        />
      </div>
    </>
  )
}

interface SectionProps {
  title: string
  target: ColorTarget
  selected: string | null
  onPick: (color: string | null) => void // 고르고 닫기
  onLive: (color: string) => void // "직접 고르기"에서 끌 때마다 미리 적용 (닫지 않음)
}

/** 색 한 구역: 최근 사용 + 팔레트. 설정 창(글꼴 및 색상 탭)에서도 쓴다 */
export function ColorSection({ title, target, selected, onPick, onLive }: SectionProps) {
  const [recent, setRecent] = useState(() => loadRecentColors(target))

  function pick(color: string | null) {
    if (color) setRecent(rememberColor(target, color))
    onPick(color)
  }

  return (
    <section className="color-section">
      {recent.length > 0 && (
        <>
          <h3>최근 사용</h3>
          <div className="swatches">
            {recent.map((c) => (
              <Swatch key={c} target={target} color={c} selected={c === selected} onPick={() => pick(c)} />
            ))}
          </div>
        </>
      )}

      <h3>{title}</h3>
      <div className="swatches">
        <button
          className={`swatch none${selected === null ? ' selected' : ''}`}
          title="없음 (기본색)"
          aria-label="없음 (기본색)"
          onMouseDown={(e) => e.preventDefault()}
          onClick={() => pick(null)}
        />
        {PALETTE.map((c) => (
          <Swatch key={c} target={target} color={c} selected={c === selected} onPick={() => pick(c)} />
        ))}
        {/* 직접 고르기: 브라우저 기본 색 선택기. 끄는 동안은 미리 보여 주고, 선택기를 닫을 때(blur) 최근 사용에 남긴다 */}
        <label className="swatch custom" title="직접 고르기">
          <input
            type="color"
            value={selected ?? '#888888'}
            aria-label={`${title} 직접 고르기`}
            onChange={(e) => onLive(e.target.value)}
            onBlur={(e) => setRecent(rememberColor(target, e.target.value))}
          />
        </label>
      </div>
    </section>
  )
}

interface SwatchProps {
  target: ColorTarget
  color: string
  selected: boolean
  onPick: () => void
}

/** 글자색 칸은 그 색의 "A", 배경색 칸은 그 색으로 채운 네모 */
function Swatch({ target, color, selected, onPick }: SwatchProps) {
  return (
    <button
      className={`swatch ${target}${selected ? ' selected' : ''}`}
      style={target === 'text' ? { color } : { background: color }}
      title={color}
      aria-label={color}
      onMouseDown={(e) => e.preventDefault()}
      onClick={onPick}
    >
      {target === 'text' ? 'A' : null}
    </button>
  )
}
