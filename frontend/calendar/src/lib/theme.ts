import type { CSSProperties } from 'react'
import type { CalendarSettings, TextStyle } from '../api/calendarApi'

/** 고른 글꼴이 없거나(다른 PC 등) 그 글꼴에 없는 글자는 뒤의 기본 글꼴로 그린다 */
const FALLBACK_FONTS = "system-ui, 'Malgun Gothic', sans-serif"

/** 글꼴 이름 → CSS font-family. 이름에 띄어쓰기·숫자가 있어도 되게 따옴표로 감싼다 */
export function fontFamily(name: string | null): string {
  return name ? `${JSON.stringify(name)}, ${FALLBACK_FONTS}` : FALLBACK_FONTS
}

/**
 * 설정 > 글꼴 및 색상, 셀 간격 → CSS 변수. index.css 는 변수만 쓰고, 어떤 값인지는 여기서 정한다.
 * 기본색(null)은 변수를 만들지 않는다 → CSS 의 var(--이름, 기본값) 이 테마에 맞는 기본색을 쓴다.
 */
export function themeVars({ cellStyle, calendarFont, entryFont, colors }: CalendarSettings): CSSProperties {
  return {
    '--cell-gap': `${cellStyle.cellGap}px`,
    '--line-gap': `${cellStyle.lineGap}px`,
    ...textVars('cal', calendarFont),
    ...textVars('entry', entryFont),
    '--rest-day-color': colors.restDayBackground ?? undefined,
    '--today-border': colors.todayBorder ?? undefined,
    '--header-button': colors.headerButton ?? undefined,
    '--holiday-text': colors.holidayText ?? undefined,
    '--solar-term-text': colors.solarTermText ?? undefined,
  } as CSSProperties
}

function textVars(prefix: string, style: TextStyle) {
  return {
    [`--${prefix}-family`]: fontFamily(style.family),
    [`--${prefix}-size`]: `${style.size}px`,
    [`--${prefix}-weight`]: style.bold ? 600 : 400,
    [`--${prefix}-style`]: style.italic ? 'italic' : 'normal',
    [`--${prefix}-color`]: style.color ?? undefined,
  }
}
