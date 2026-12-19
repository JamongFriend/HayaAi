import { useEffect, useRef, useState } from 'react'
import type { TextStyle } from '../api/calendarApi'
import { isDesktop, type InstalledFont } from '../lib/desktop'
import { fontFamily } from '../lib/theme'
import { ColorSection } from './ColorPicker'
import { NumberRow, ToggleRow } from './settingsParts'

/** 서버 TextStyle 의 범위와 같게 */
const MIN_SIZE = 8
const MAX_SIZE = 32

interface Props {
  value: TextStyle
  fonts: InstalledFont[] | null // 아직 못 받았으면 null
  onChange: (value: TextStyle) => void
  onLive: (value: TextStyle) => void // 색을 끄는 동안 (저장은 멈춘 뒤 한 번)
}

/** 글꼴 고르기: 설치된 글꼴 목록(각자 그 글꼴로 표시) + 크기 + 굵게·기울임 + 글자색. 고르는 즉시 적용된다 */
export function FontPicker({ value, fonts, onChange, onLive }: Props) {
  const [query, setQuery] = useState('')
  const list = useRef<HTMLDivElement>(null)

  // 처음 열 때(목록을 늦게 받으면 받은 뒤) 지금 쓰는 글꼴이 보이게 스크롤한다
  useEffect(() => {
    list.current?.querySelector('[aria-selected="true"]')?.scrollIntoView({ block: 'center' })
  }, [fonts])

  const keyword = query.trim().toLowerCase()
  const shown = (fonts ?? []).filter((f) => f.name.toLowerCase().includes(keyword))

  return (
    <div className="font-picker">
      <p
        className="font-preview"
        style={{
          fontFamily: fontFamily(value.family),
          fontSize: value.size,
          fontWeight: value.bold ? 600 : 400,
          fontStyle: value.italic ? 'italic' : 'normal',
          color: value.color ?? undefined,
        }}
      >
        가나다라 AaBbCc 123
      </p>

      <input
        type="search"
        placeholder="글꼴 찾기"
        aria-label="글꼴 찾기"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
      />
      <div className="font-list" role="listbox" aria-label="글꼴" ref={list}>
        {keyword === '' && (
          <FontOption name="기본 글꼴" family={null} selected={value.family === null} onPick={() => onChange({ ...value, family: null })} />
        )}
        {shown.map((f) => (
          <FontOption
            key={f.name}
            name={f.name}
            family={f.name}
            note={f.korean ? undefined : '영문'}
            selected={value.family === f.name}
            onPick={() => onChange({ ...value, family: f.name })}
          />
        ))}
        {fonts === null && <p className="settings-empty">글꼴을 불러오는 중…</p>}
        {fonts !== null && shown.length === 0 && (
          <p className="settings-empty">{isDesktop ? '찾는 글꼴이 없어요.' : '다른 글꼴은 데스크톱 창에서 고를 수 있어요.'}</p>
        )}
      </div>

      <NumberRow label="크기 (px)" value={value.size} min={MIN_SIZE} max={MAX_SIZE} onChange={(size) => onChange({ ...value, size })} />
      <ToggleRow label="굵게" checked={value.bold} onChange={(bold) => onChange({ ...value, bold })} />
      <ToggleRow label="기울임" checked={value.italic} onChange={(italic) => onChange({ ...value, italic })} />
      <ColorSection
        title="글자색"
        target="text"
        selected={value.color}
        onPick={(color) => onChange({ ...value, color })}
        onLive={(color) => onLive({ ...value, color })}
      />
    </div>
  )
}

interface FontOptionProps {
  name: string
  family: string | null
  note?: string
  selected: boolean
  onPick: () => void
}

function FontOption({ name, family, note, selected, onPick }: FontOptionProps) {
  return (
    <button role="option" aria-selected={selected} className="font-option" style={{ fontFamily: fontFamily(family) }} title={name} onClick={onPick}>
      <span>{name}</span>
      {note && <small>{note}</small>}
    </button>
  )
}
