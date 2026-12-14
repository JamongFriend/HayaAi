import { useEffect, useState, type ReactNode } from 'react'
import { calendarApi, type CalendarSettings, type InstalledFont, type TextStyle } from '../api/calendarApi'
import type { ColorTarget } from '../lib/colors'
import { fontFamily } from '../lib/theme'
import { ColorSection } from './ColorPicker'
import { FontPicker } from './FontPicker'
import { Popover } from './Popover'
import { Section, SettingRow } from './settingsParts'

type ColorKey = keyof CalendarSettings['colors']

const COLORS: { key: ColorKey; label: string; hint?: string; target: ColorTarget }[] = [
  { key: 'calendarBackground', label: '캘린더 배경', hint: '비치는 정도는 캘린더 탭의 투명도로', target: 'background' },
  { key: 'restDayBackground', label: '쉬는 날 배경', hint: '공휴일과 고급 탭에서 고른 요일의 칸', target: 'background' },
  { key: 'todayBorder', label: '오늘 테두리', target: 'background' },
  { key: 'headerButton', label: '머리글 버튼', hint: '오른쪽 위 이전 달 · 다음 달 · 옵션', target: 'background' },
  { key: 'holidayText', label: '공휴일 이름', target: 'text' },
  { key: 'solarTermText', label: '절기 이름', target: 'text' },
]

interface Props {
  settings: CalendarSettings
  onChange: (settings: CalendarSettings) => void
  onChangeSoon: (settings: CalendarSettings) => void // 화면엔 바로, 저장은 멈춘 뒤 한 번 (색을 끄는 동안)
}

/** 글꼴 및 색상 탭: 글꼴(캘린더 / 항목) / 기타 색상. 투명도는 캘린더 탭에 있다 */
export function FontSettingsTab({ settings, onChange, onChangeSoon }: Props) {
  const [fonts, setFonts] = useState<InstalledFont[] | null>(null)
  const { calendarFont, entryFont, colors } = settings

  useEffect(() => {
    calendarApi
      .listFonts()
      .then(setFonts)
      .catch(() => setFonts([])) // 목록을 못 받아도 크기·색은 고를 수 있다
  }, [])

  return (
    <>
      <Section title="글꼴">
        <FontRow
          label="캘린더 글꼴"
          hint="날짜, 요일, 제목. 색을 고르면 주말도 그 색"
          value={calendarFont}
          fonts={fonts}
          onChange={(v) => onChange({ ...settings, calendarFont: v })}
          onLive={(v) => onChangeSoon({ ...settings, calendarFont: v })}
        />
        <FontRow
          label="항목 글꼴"
          hint="칸에 적은 내용. 색을 따로 고른 항목은 그 색 그대로"
          value={entryFont}
          fonts={fonts}
          onChange={(v) => onChange({ ...settings, entryFont: v })}
          onLive={(v) => onChangeSoon({ ...settings, entryFont: v })}
        />
      </Section>

      <Section title="기타 색상">
        {COLORS.map(({ key, label, hint, target }) => (
          <PopoverRow key={key} label={label} hint={hint} button={<ColorChip color={colors[key]} />}>
            {(close) => (
              <ColorSection
                title={label}
                target={target}
                selected={colors[key]}
                onPick={(color) => {
                  onChange({ ...settings, colors: { ...colors, [key]: color } })
                  close()
                }}
                onLive={(color) => onChangeSoon({ ...settings, colors: { ...colors, [key]: color } })}
              />
            )}
          </PopoverRow>
        ))}
      </Section>
    </>
  )
}

interface FontRowProps {
  label: string
  hint: string
  value: TextStyle
  fonts: InstalledFont[] | null
  onChange: (value: TextStyle) => void
  onLive: (value: TextStyle) => void
}

function FontRow({ label, hint, value, fonts, onChange, onLive }: FontRowProps) {
  return (
    <PopoverRow
      label={label}
      hint={hint}
      button={
        <>
          <ColorChip color={value.color} />
          <span className="font-name" style={{ fontFamily: fontFamily(value.family) }}>
            {value.family ?? '기본 글꼴'}
          </span>
          <small>{value.size}</small>
        </>
      }
    >
      {() => <FontPicker value={value} fonts={fonts} onChange={onChange} onLive={onLive} />}
    </PopoverRow>
  )
}

interface PopoverRowProps {
  label: string
  hint?: string
  button: ReactNode
  children: (close: () => void) => ReactNode
}

/** 설정 한 줄 + 누르면 아래에 뜨는 창 */
function PopoverRow({ label, hint, button, children }: PopoverRowProps) {
  const [anchor, setAnchor] = useState<DOMRect | null>(null)
  const close = () => setAnchor(null)
  return (
    <SettingRow label={label} hint={hint}>
      <button
        className="popover-button"
        aria-haspopup="dialog"
        aria-expanded={anchor !== null}
        aria-label={`${label} 고르기`}
        onClick={(e) => setAnchor(e.currentTarget.getBoundingClientRect())}
      >
        {button}
        <span aria-hidden="true">▾</span>
      </button>
      {anchor && (
        <Popover anchor={anchor} label={label} onClose={close}>
          {children(close)}
        </Popover>
      )}
    </SettingRow>
  )
}

/** 지금 색. 기본색이면 사선 칸 (색 고르기의 "없음"과 같은 모양) */
function ColorChip({ color }: { color: string | null }) {
  return <span className={`color-chip${color ? '' : ' none'}`} style={color ? { background: color } : undefined} title={color ?? '기본색'} />
}
