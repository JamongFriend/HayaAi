import { useEffect, useState, type ReactNode } from 'react'
import type { CalendarSettings, CalendarStyle } from '../api/calendarApi'
import { AdvancedIcon, CellIcon, FontIcon, LayoutIcon } from './icons'

/**
 * 설정 창 (옵션 메뉴 → 설정). 왼쪽 탭 4개 + 오른쪽 탭 내용.
 *
 * 탭 구성은 참고 앱을 따른다 (메모, 제품 정보 탭은 필요 없어서 뺐다).
 * 탭 안의 묶음 하나가 서버 설정(CalendarSetting)의 @Embedded 값 하나와 대응한다.
 *   - 캘린더 > 스타일 → layout, 디스플레이 효과 → display, 휴일 표시 → holiday, 음력 및 절기 표시 → lunar
 *   - 나머지 묶음/탭  → 항목이 정해지는 대로 추가
 *
 * 저장 버튼이 없다: 고르는 즉시 화면에 반영하고 서버에 저장한다 (useCalendarSettings).
 * 닫기: ✕ 버튼, Esc, 창 바깥 클릭
 */

type TabId = 'layout' | 'cell' | 'font' | 'advanced'

const TABS: { id: TabId; label: string; icon: ReactNode }[] = [
  { id: 'layout', label: '캘린더', icon: <LayoutIcon /> },
  { id: 'cell', label: '셀', icon: <CellIcon /> },
  { id: 'font', label: '글꼴 및 색상', icon: <FontIcon /> },
  { id: 'advanced', label: '고급', icon: <AdvancedIcon /> },
]

/** 서버 LayoutOptions 의 범위와 같게 */
const MIN_ROWS = 3
const MAX_ROWS = 10
const MAX_PAST_WEEKS = 4
const MAX_TRANSPARENCY = 90

interface Props {
  settings: CalendarSettings
  error: string | null
  onChange: (settings: CalendarSettings) => void
  onReset: () => void
  onClose: () => void
}

export function SettingsDialog({ settings, error, onChange, onReset, onClose }: Props) {
  const [tabId, setTabId] = useState<TabId>('layout')
  const tab = TABS.find((t) => t.id === tabId) ?? TABS[0]

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="settings-overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className="settings-dialog" role="dialog" aria-modal="true" aria-labelledby="settings-title">
        <header className="settings-titlebar">
          <span id="settings-title">설정</span>
          <button className="icon-button" onClick={onClose} aria-label="닫기" title="닫기 (Esc)">
            ✕
          </button>
        </header>

        <div className="settings-body">
          <nav className="settings-tabs" role="tablist" aria-label="설정 분류">
            {TABS.map((t) => (
              <button
                key={t.id}
                role="tab"
                aria-selected={t.id === tabId}
                className={`settings-tab${t.id === tabId ? ' active' : ''}`}
                onClick={() => setTabId(t.id)}
              >
                <span className="settings-tab-icon">{t.icon}</span>
                {t.label}
              </button>
            ))}

            <button className="settings-reset" onClick={onReset} title="모든 설정을 처음 값으로">
              기본값으로 되돌리기
            </button>
          </nav>

          <section className="settings-content" role="tabpanel" aria-label={tab.label}>
            <h2>{tab.label}</h2>
            {error && (
              <p className="settings-error" role="alert">
                {error}
              </p>
            )}
            {tabId === 'layout' ? (
              <CalendarTab settings={settings} onChange={onChange} />
            ) : (
              <Section title="준비 중">
                <p className="settings-empty">이 탭의 항목은 아직 정해지지 않았어요.</p>
              </Section>
            )}
          </section>
        </div>
      </div>
    </div>
  )
}

/** 캘린더 탭: 스타일 / 디스플레이 효과 / 휴일 표시 / 음력 및 절기 표시 */
function CalendarTab({ settings, onChange }: { settings: CalendarSettings; onChange: (s: CalendarSettings) => void }) {
  const { style, maxRows, pastWeeks } = settings.layout
  const display = settings.display

  function changeDisplay(patch: Partial<CalendarSettings['display']>) {
    onChange({ ...settings, display: { ...display, ...patch } })
  }

  /** 스타일 묶음 일부만 바꿔서 저장. 최대 행을 줄여 지나간 주가 넘치면 함께 줄인다 (서버 규칙: 지나간 주 < 최대 행) */
  function changeLayout(patch: Partial<CalendarSettings['layout']>) {
    const next = { ...settings.layout, ...patch }
    next.pastWeeks = Math.min(next.pastWeeks, next.maxRows - 1)
    onChange({ ...settings, layout: next })
  }

  return (
    <>
      <Section title="스타일">
        <div className="style-choices" role="radiogroup" aria-label="보기 방식">
          <StyleChoice
            value="ROLLING_MONTH"
            selected={style}
            label="변동 월"
            description="앞뒤 달이 조금씩 보여요"
            onSelect={(v) => changeLayout({ style: v })}
          >
            <RollingMonthPicture />
          </StyleChoice>
          <StyleChoice
            value="FULL_MONTH"
            selected={style}
            label="전체 월"
            description="그 달만 보여요"
            onSelect={(v) => changeLayout({ style: v })}
          >
            <FullMonthPicture />
          </StyleChoice>
        </div>

        <SettingRow label="최대 행" hint="한 화면에 보이는 주 수. 더 많으면 스크롤">
          <select value={maxRows} onChange={(e) => changeLayout({ maxRows: Number(e.target.value) })}>
            {range(MIN_ROWS, MAX_ROWS).map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </select>
        </SettingRow>

        <SettingRow label="지나간 주 표시" hint="이번 달을 열 때 오늘보다 몇 주 앞부터 보일지">
          <select value={pastWeeks} onChange={(e) => changeLayout({ pastWeeks: Number(e.target.value) })}>
            {range(0, Math.min(MAX_PAST_WEEKS, maxRows - 1)).map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </select>
        </SettingRow>
      </Section>

      <Section title="디스플레이 효과">
        <ToggleRow
          label="월 간격"
          hint={style === 'FULL_MONTH' ? '변동 월에서만 쓸 수 있어요' : '달이 바뀌는 곳에서 줄을 나눠요'}
          checked={display.monthGap}
          disabled={style === 'FULL_MONTH'}
          onChange={(v) => changeDisplay({ monthGap: v })}
        />
        <ToggleRow
          label="주 번호"
          hint="줄 왼쪽에 그 해의 몇 번째 주인지"
          checked={display.weekNumbers}
          onChange={(v) => changeDisplay({ weekNumbers: v })}
        />
        <ToggleRow label="그림자" checked={display.shadow} onChange={(v) => changeDisplay({ shadow: v })} />
        <ToggleRow
          label="유리 효과"
          hint="칸 뒤에 비치는 것을 흐리게 (바탕화면 창에서 잘 보여요)"
          checked={display.glass}
          onChange={(v) => changeDisplay({ glass: v })}
        />
        <TransparencyRow value={display.transparency} onChange={(v) => changeDisplay({ transparency: v })} />
      </Section>
      <Section title="휴일 표시">
        <ToggleRow
          label="공휴일"
          hint="대한민국 공휴일을 빨간 날짜와 이름으로"
          checked={settings.holiday.show}
          onChange={(v) => onChange({ ...settings, holiday: { show: v } })}
        />
      </Section>
      <Section title="음력 및 절기 표시">
        <ToggleRow
          label="음력"
          hint="날짜마다 음력 날짜 (윤달은 '윤')"
          checked={settings.lunar.showLunar}
          onChange={(v) => onChange({ ...settings, lunar: { ...settings.lunar, showLunar: v } })}
        />
        <ToggleRow
          label="절기"
          hint="24절기 이름 (입춘, 대설 등)"
          checked={settings.lunar.showSolarTerms}
          onChange={(v) => onChange({ ...settings, lunar: { ...settings.lunar, showSolarTerms: v } })}
        />
      </Section>
    </>
  )
}

// ---- 작은 부품 ----

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="settings-section">
      <h3>{title}</h3>
      {children}
    </div>
  )
}

/** 설정 한 줄: 왼쪽 이름(+설명), 오른쪽 입력 */
function SettingRow({ label, hint, children }: { label: string; hint?: string; children: ReactNode }) {
  return (
    <label className="setting-row">
      <span>
        {label}
        {hint && <small>{hint}</small>}
      </span>
      {children}
    </label>
  )
}

/** 켜기/끄기 한 줄 */
function ToggleRow(props: { label: string; hint?: string; checked: boolean; disabled?: boolean; onChange: (v: boolean) => void }) {
  const { label, hint, checked, disabled, onChange } = props
  return (
    <SettingRow label={label} hint={hint}>
      <button
        role="switch"
        aria-checked={checked}
        className="switch"
        disabled={disabled}
        onClick={() => onChange(!checked)}
      />
    </SettingRow>
  )
}

/**
 * 투명도 슬라이더. 끄는 동안 화면에는 바로 보여 주고, 서버 저장은 손을 뗄 때 한 번만 (드래그 중 요청 수십 번 방지)
 */
function TransparencyRow({ value, onChange }: { value: number; onChange: (v: number) => void }) {
  const [draft, setDraft] = useState(value)
  const [dragging, setDragging] = useState(false)
  const shown = dragging ? draft : value

  useEffect(() => {
    if (!dragging) return
    // 드래그 중 미리보기: 저장하지 않고 화면 변수만 바꾼다 (App 의 useEffect 와 같은 계산)
    const alpha = 1 - draft / 100
    document.documentElement.style.setProperty('--panel-alpha', String(alpha))
    document.documentElement.style.setProperty('--panel-dim-alpha', String(alpha * 0.73))
  }, [draft, dragging])

  function commit() {
    if (!dragging) return // 드래그하지 않은 키/포인터 입력에서 예전 draft 를 저장하지 않게
    setDragging(false)
    if (draft !== value) onChange(draft)
  }

  return (
    <SettingRow label="투명도" hint="칸 배경이 비치는 정도">
      <span>
        <input
          type="range"
          min={0}
          max={MAX_TRANSPARENCY}
          step={5}
          value={shown}
          onChange={(e) => {
            setDragging(true)
            setDraft(Number(e.target.value))
          }}
          onPointerUp={commit}
          onKeyUp={commit}
          onBlur={commit}
        />
        <span className="range-value">{shown}%</span>
      </span>
    </SettingRow>
  )
}

interface StyleChoiceProps {
  value: CalendarStyle
  selected: CalendarStyle
  label: string
  description: string
  onSelect: (value: CalendarStyle) => void
  children: ReactNode
}

/** 보기 방식 카드 (그림 + 이름). 고른 카드는 파란 테두리 */
function StyleChoice({ value, selected, label, description, onSelect, children }: StyleChoiceProps) {
  const checked = value === selected
  return (
    <button
      role="radio"
      aria-checked={checked}
      className={`style-choice${checked ? ' selected' : ''}`}
      onClick={() => onSelect(value)}
      title={description}
    >
      {children}
      <span>{label}</span>
    </button>
  )
}

/** 변동 월 그림: 가운데 그 달 + 위아래로 걸친 앞뒤 달 칸 (옅게) */
function RollingMonthPicture() {
  return (
    <svg width="64" height="56" viewBox="0 0 64 56" aria-hidden="true">
      {miniGrid().map(({ x, y, row }) => {
        const adjacent = (row === 0 && x > 18) || (row === 5 && x < 40)
        const outside = (row === 0 && x <= 18) || (row === 5 && x >= 40)
        return outside ? null : (
          <rect key={`${x}-${y}`} x={x} y={y} width="7" height="7" rx="1" opacity={adjacent ? 0.35 : 0.85} fill="currentColor" />
        )
      })}
    </svg>
  )
}

/** 전체 월 그림: 그 달 칸만 */
function FullMonthPicture() {
  return (
    <svg width="64" height="56" viewBox="0 0 64 56" aria-hidden="true">
      {miniGrid()
        .filter(({ row }) => row > 0 && row < 5)
        .map(({ x, y }) => (
          <rect key={`${x}-${y}`} x={x} y={y} width="7" height="7" rx="1" opacity={0.85} fill="currentColor" />
        ))}
    </svg>
  )
}

/** 7열 x 6줄 작은 칸 좌표 */
function miniGrid() {
  return Array.from({ length: 42 }, (_, i) => ({ x: 4 + (i % 7) * 8.2, y: 3 + Math.floor(i / 7) * 8.5, row: Math.floor(i / 7) }))
}

function range(from: number, to: number): number[] {
  return Array.from({ length: to - from + 1 }, (_, i) => from + i)
}
