// 팝업 하단 도구 아이콘. 외부 아이콘 리소스를 쓰지 않고 단순한 선 도형으로 직접 그렸다.
// stroke="currentColor" 라서 버튼 글자색(활성/비활성/hover)을 그대로 따른다.

import type { ReactNode } from 'react'

function Svg({ children }: { children: ReactNode }) {
  return (
    <svg
      width="16"
      height="16"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {children}
    </svg>
  )
}

/** 완료: 원 안의 체크 */
export const DoneIcon = () => (
  <Svg>
    <circle cx="12" cy="12" r="9" />
    <path d="M8 12.5l3 3 5-6" />
  </Svg>
)

/** 색상: 글자 A 와 그 아래 색 막대 */
export const ColorIcon = () => (
  <Svg>
    <path d="M7 16L12 4l5 12" />
    <path d="M9 11.5h6" />
    <path d="M5 20h14" />
  </Svg>
)

/** 반복: 위아래로 도는 두 화살표 */
export const RepeatIcon = () => (
  <Svg>
    <path d="M4 10a7 7 0 0 1 13-3" />
    <path d="M17 3v4h-4" />
    <path d="M20 14a7 7 0 0 1-13 3" />
    <path d="M7 21v-4h4" />
  </Svg>
)

/** 삭제: 휴지통 */
export const TrashIcon = () => (
  <Svg>
    <path d="M5 7h14" />
    <path d="M9 7V4h6v3" />
    <path d="M7 7l1 13h8l1-13" />
  </Svg>
)

/** 알림: 종 */
export const AlarmIcon = () => (
  <Svg>
    <path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z" />
    <path d="M10 21h4" />
  </Svg>
)

/** 카운트다운: 모래시계 */
export const CountdownIcon = () => (
  <Svg>
    <path d="M7 3h10" />
    <path d="M7 21h10" />
    <path d="M8 3c0 5 8 5 8 9s-8 4-8 9" />
    <path d="M16 3c0 5-8 5-8 9s8 4 8 9" />
  </Svg>
)

/** 기록: 목록 문서 */
export const HistoryIcon = () => (
  <Svg>
    <rect x="5" y="3" width="14" height="18" rx="2" />
    <path d="M9 8h6" />
    <path d="M9 12h6" />
    <path d="M9 16h3" />
  </Svg>
)

// ---- 머리글 ----

/** 이전 달: 왼쪽 꺾쇠 */
export const PrevIcon = () => (
  <Svg>
    <path d="M15 5l-7 7 7 7" />
  </Svg>
)

/** 다음 달: 오른쪽 꺾쇠 */
export const NextIcon = () => (
  <Svg>
    <path d="M9 5l7 7-7 7" />
  </Svg>
)

/** 옵션: 가로줄 세 개와 조절 손잡이 */
export const OptionsIcon = () => (
  <Svg>
    <path d="M4 6h16" />
    <path d="M4 12h16" />
    <path d="M4 18h16" />
    <circle cx="9" cy="6" r="2" fill="currentColor" />
    <circle cx="15" cy="12" r="2" fill="currentColor" />
    <circle cx="7" cy="18" r="2" fill="currentColor" />
  </Svg>
)

// ---- 옵션 메뉴 (묶음 첫 항목에만 붙인다) ----

/** 찾기: 돋보기 */
export const SearchIcon = () => (
  <Svg>
    <circle cx="11" cy="11" r="6" />
    <path d="M20 20l-4.5-4.5" />
  </Svg>
)

/** 창: 네 방향 화살표 */
export const WindowIcon = () => (
  <Svg>
    <path d="M12 3v18" />
    <path d="M3 12h18" />
    <path d="M9 6l3-3 3 3" />
    <path d="M9 18l3 3 3-3" />
    <path d="M6 9l-3 3 3 3" />
    <path d="M18 9l3 3-3 3" />
  </Svg>
)

/** 설정: 톱니 대신 단순한 조절판 */
export const SettingsIcon = () => (
  <Svg>
    <rect x="4" y="4" width="16" height="16" rx="3" />
    <path d="M8 9h8" />
    <path d="M8 15h8" />
    <circle cx="11" cy="9" r="1.5" fill="currentColor" />
    <circle cx="14" cy="15" r="1.5" fill="currentColor" />
  </Svg>
)

/** 종료: 전원 */
export const PowerIcon = () => (
  <Svg>
    <path d="M12 3v8" />
    <path d="M7 6.5a7 7 0 1 0 10 0" />
  </Svg>
)

// ---- 설정 창 탭 ----

/** 캘린더 구조: 3x3 격자 */
export const LayoutIcon = () => (
  <Svg>
    <rect x="3" y="3" width="18" height="18" rx="2" />
    <path d="M3 9h18" />
    <path d="M3 15h18" />
    <path d="M9 3v18" />
    <path d="M15 3v18" />
  </Svg>
)

/** 셀: 칸 하나와 그 안의 줄 */
export const CellIcon = () => (
  <Svg>
    <rect x="4" y="4" width="16" height="16" rx="2" />
    <path d="M8 9h8" />
    <path d="M8 13h6" />
  </Svg>
)

/** 글꼴 및 색상: 글자 A 와 물방울 */
export const FontIcon = () => (
  <Svg>
    <path d="M3 18L8 6l5 12" />
    <path d="M5 14h6" />
    <path d="M18 10c-1.5 2-2.5 3.3-2.5 4.5a2.5 2.5 0 0 0 5 0c0-1.2-1-2.5-2.5-4.5z" />
  </Svg>
)

/** 고급: 세로 조절 막대 */
export const AdvancedIcon = () => (
  <Svg>
    <path d="M6 4v16" />
    <path d="M12 4v16" />
    <path d="M18 4v16" />
    <circle cx="6" cy="9" r="2" fill="currentColor" />
    <circle cx="12" cy="15" r="2" fill="currentColor" />
    <circle cx="18" cy="7" r="2" fill="currentColor" />
  </Svg>
)
