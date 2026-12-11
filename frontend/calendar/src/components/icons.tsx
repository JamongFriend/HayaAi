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
