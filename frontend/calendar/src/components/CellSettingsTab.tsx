import type { CalendarSettings, EditSound, EntryMarker } from '../api/calendarApi'
import { playSound } from '../lib/sounds'
import { NumberRow, Section, SettingRow, StyleChoice, ToggleRow } from './settingsParts'

/** 서버 CellStyleOptions.MAX_GAP 과 같게 */
const MAX_GAP = 10

const MARKERS: { value: EntryMarker; label: string; description: string }[] = [
  { value: 'NONE', label: '없음', description: '내용만 보여요' },
  { value: 'NUMBER', label: '번호', description: '1. 2. 3. 순서로' },
  { value: 'DOT', label: '점', description: '항목마다 점 하나' },
]

const SOUNDS: { value: EditSound; label: string }[] = [
  { value: 'NONE', label: '없음' },
  { value: 'TICK', label: '틱' },
  { value: 'POP', label: '톡' },
  { value: 'BELL', label: '종' },
]

interface Props {
  settings: CalendarSettings
  onChange: (settings: CalendarSettings) => void
}

/** 셀 탭: 스타일 / 표시 / 동작 / 소리 */
export function CellSettingsTab({ settings, onChange }: Props) {
  const { cellStyle, cellDisplay, cellBehavior, cellSound } = settings

  const changeStyle = (patch: Partial<CalendarSettings['cellStyle']>) =>
    onChange({ ...settings, cellStyle: { ...cellStyle, ...patch } })
  const changeDisplay = (patch: Partial<CalendarSettings['cellDisplay']>) =>
    onChange({ ...settings, cellDisplay: { ...cellDisplay, ...patch } })
  const changeBehavior = (patch: Partial<CalendarSettings['cellBehavior']>) =>
    onChange({ ...settings, cellBehavior: { ...cellBehavior, ...patch } })

  return (
    <>
      <Section title="스타일">
        <div className="style-choices" role="radiogroup" aria-label="항목 앞 표시">
          {MARKERS.map(({ value, label, description }) => (
            <StyleChoice
              key={value}
              value={value}
              selected={cellStyle.marker}
              label={label}
              description={description}
              onSelect={(marker) => changeStyle({ marker })}
            >
              <MarkerPicture marker={value} />
            </StyleChoice>
          ))}
        </div>
        <NumberRow
          label="칸 간격"
          hint="날짜 칸 사이 (px)"
          value={cellStyle.cellGap}
          min={0}
          max={MAX_GAP}
          onChange={(cellGap) => changeStyle({ cellGap })}
        />
        <NumberRow
          label="줄 간격"
          hint="칸 안의 항목 사이 (px)"
          value={cellStyle.lineGap}
          min={0}
          max={MAX_GAP}
          onChange={(lineGap) => changeStyle({ lineGap })}
        />
      </Section>

      <Section title="표시">
        <ToggleRow
          label="편집 창 체크박스"
          hint="편집 창의 줄마다 완료 체크박스"
          checked={cellDisplay.editorCheckbox}
          onChange={(v) => changeDisplay({ editorCheckbox: v })}
        />
        <ToggleRow
          label="달력 칸 체크박스"
          hint="편집 창을 열지 않고 바로 완료할 수 있어요"
          checked={cellDisplay.cellCheckbox}
          onChange={(v) => changeDisplay({ cellCheckbox: v })}
        />
        <ToggleRow
          label="한 줄로 줄이기"
          hint="긴 내용은 끝을 …로 줄여요. 끄면 줄을 바꿔 다 보여요"
          checked={cellDisplay.singleLine}
          onChange={(v) => changeDisplay({ singleLine: v })}
        />
        <ToggleRow
          label="완료한 항목 보이기"
          hint="꺼도 지워지지 않고, 편집 창에는 그대로 있어요"
          checked={cellDisplay.showDone}
          onChange={(v) => changeDisplay({ showDone: v })}
        />
        <ToggleRow
          label="완료 아이콘"
          hint={cellDisplay.cellCheckbox ? '달력 칸 체크박스를 쓰면 체크박스로 보여요' : '완료한 항목 앞에 ✓'}
          checked={cellDisplay.doneIcon}
          disabled={cellDisplay.cellCheckbox || !cellDisplay.showDone}
          onChange={(v) => changeDisplay({ doneIcon: v })}
        />
      </Section>

      <Section title="동작">
        <ToggleRow
          label="완료한 항목은 아래로"
          hint="보이는 순서만 바뀌어요. 끄면 적은 순서로 돌아와요"
          checked={cellBehavior.doneToBottom}
          onChange={(v) => changeBehavior({ doneToBottom: v })}
        />
        <ToggleRow
          label="시각순으로 보기"
          hint="시각을 적은 항목이 위로, 나머지는 적은 순서대로"
          checked={cellBehavior.sortByTime}
          onChange={(v) => changeBehavior({ sortByTime: v })}
        />
        <ToggleRow
          label="칸 높이 자동 맞춤"
          hint="항목이 많은 주는 높게, 적은 주는 낮게"
          checked={cellBehavior.autoHeight}
          onChange={(v) => changeBehavior({ autoHeight: v })}
        />
      </Section>

      <Section title="소리">
        <SettingRow label="편집 저장 소리" hint="고르면 한 번 들려줘요">
          <select
            value={cellSound.editSaved}
            onChange={(e) => {
              const editSaved = e.target.value as EditSound
              playSound(editSaved)
              onChange({ ...settings, cellSound: { editSaved } })
            }}
          >
            {SOUNDS.map(({ value, label }) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </SettingRow>
      </Section>
    </>
  )
}

/** 항목 앞 표시 그림: 세 줄 + 앞에 번호/점 */
function MarkerPicture({ marker }: { marker: EntryMarker }) {
  const lineStart = marker === 'NONE' ? 8 : 20
  return (
    <svg width="64" height="56" viewBox="0 0 64 56" fill="currentColor" aria-hidden="true">
      {[12, 28, 44].map((y, i) => (
        <g key={y}>
          {marker === 'NUMBER' && (
            <text x="7" y={y + 4} fontSize="11" fontWeight="700">
              {i + 1}
            </text>
          )}
          {marker === 'DOT' && <circle cx="11" cy={y} r="3" />}
          <rect x={lineStart} y={y - 2.5} width={[56, 48, 40][i] - lineStart} height="5" rx="2.5" opacity="0.45" />
        </g>
      ))}
    </svg>
  )
}
