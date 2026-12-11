// 색상 팔레트와 "최근 사용" 기록.
// 서버에는 색 이름이 아니라 '#rrggbb' 값만 저장한다 → 팔레트를 바꿔도 이미 칠한 색은 그대로 남는다.

/**
 * 고를 수 있는 색 (22개). 화면에서는 8칸씩 3줄로 놓고, 맨 앞에 "없음", 맨 끝에 "직접 고르기"를 더해 24칸을 채운다.
 * 1줄: 밝은 색, 2줄: 진한 색, 3줄: 회색·연한 색
 */
export const PALETTE = [
  '#ff8a8a', '#ffb74d', '#fff176', '#c5e1a5', '#90caf9', '#ce93d8', '#d7b899',
  '#222222', '#e53935', '#f4511e', '#f9a825', '#2e7d32', '#3949ab', '#6a1b9a', '#26a69a',
  '#7cb342', '#9e9e9e', '#f8bbd0', '#ffe0cc', '#c8f0e6', '#dbeafe', '#ddd6fe',
]

export type ColorTarget = 'text' | 'background'

const RECENT_LIMIT = 8
const storageKey = (target: ColorTarget) => `haya.calendar.recentColors.${target}`

/**
 * 최근 사용한 색 (최근 것이 앞). 브라우저 localStorage 에 둔다:
 * 데이터가 아니라 "이 화면을 쓰는 사람의 편의" 값이라 서버 DB 까지 갈 필요가 없다. (나중에 Setting 으로 옮길 수 있음)
 */
export function loadRecentColors(target: ColorTarget): string[] {
  try {
    const saved = JSON.parse(localStorage.getItem(storageKey(target)) ?? '[]')
    return Array.isArray(saved) ? saved.filter((c) => typeof c === 'string').slice(0, RECENT_LIMIT) : []
  } catch {
    return [] // 저장 값이 깨져 있으면 무시
  }
}

/** 색을 맨 앞에 넣고(이미 있으면 앞으로 옮김) 저장. 바뀐 목록을 돌려준다 */
export function rememberColor(target: ColorTarget, color: string): string[] {
  const next = [color, ...loadRecentColors(target).filter((c) => c !== color)].slice(0, RECENT_LIMIT)
  try {
    localStorage.setItem(storageKey(target), JSON.stringify(next))
  } catch {
    // 저장 공간이 막혀 있어도 색 고르기 자체는 되게 한다
  }
  return next
}

/**
 * 날짜 칸 배경: 고른 색을 그대로 칠하면 글자가 묻힐 수 있어서 기본 패널색과 섞어 조금 옅게 칠한다.
 * (칸 배경은 테마에 따라 밝거나 어두우므로 CSS 의 color-mix 로 섞는다)
 */
export function cellBackground(color: string): string {
  return `color-mix(in srgb, ${color} 70%, var(--panel))`
}
