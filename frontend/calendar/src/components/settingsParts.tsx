import type { ReactNode } from 'react'

/** 설정 창의 탭들이 함께 쓰는 작은 부품 */

export function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="settings-section">
      <h3>{title}</h3>
      {children}
    </div>
  )
}

/** 설정 한 줄: 왼쪽 이름(+설명), 오른쪽 입력 */
export function SettingRow({ label, hint, children }: { label: string; hint?: string; children: ReactNode }) {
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
export function ToggleRow(props: { label: string; hint?: string; checked: boolean; disabled?: boolean; onChange: (v: boolean) => void }) {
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

interface NumberRowProps {
  label: string
  hint?: string
  value: number
  min: number
  max: number
  onChange: (value: number) => void
}

/** 숫자 고르기 한 줄 (min ~ max) */
export function NumberRow({ label, hint, value, min, max, onChange }: NumberRowProps) {
  return (
    <SettingRow label={label} hint={hint}>
      <select value={value} onChange={(e) => onChange(Number(e.target.value))}>
        {Array.from({ length: max - min + 1 }, (_, i) => min + i).map((n) => (
          <option key={n} value={n}>
            {n}
          </option>
        ))}
      </select>
    </SettingRow>
  )
}

interface StyleChoiceProps<T extends string> {
  value: T
  selected: T
  label: string
  description: string
  onSelect: (value: T) => void
  children: ReactNode
}

/** 보기 방식 카드 (그림 + 이름). 고른 카드는 파란 테두리 */
export function StyleChoice<T extends string>({ value, selected, label, description, onSelect, children }: StyleChoiceProps<T>) {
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
