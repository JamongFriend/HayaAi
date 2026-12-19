import { useEffect, useState, type ReactNode } from 'react'
import { logout } from '../api/auth'
import { desktop, isDesktop } from '../lib/desktop'
import { PowerIcon, RepeatIcon, SearchIcon, SettingsIcon, WindowIcon } from './icons'

interface Props {
  month: Date // 지금 보고 있는 달 (날짜로 이동 입력칸의 처음 값)
  onJump: (month: Date) => void
  onAdjustWindow: () => void
  onOpenRecurrences: () => void
  onOpenSettings: () => void
  onClose: () => void
}

/** 메뉴 항목. onSelect 가 없으면 회색이고 누를 수 없다 */
interface Item {
  label: string
  icon?: ReactNode
  onSelect?: () => void
  later?: string // 준비 중일 때 언제 만들지 (마우스를 올리면 보인다)
  disabledReason?: string // 만들어져 있지만 지금은 쓸 수 없는 이유
}

/**
 * 머리글 오른쪽 옵션 버튼의 메뉴. 참고 앱의 메뉴 구성(묶음과 순서)을 따르고, 이름은 같은 뜻의 우리 말로 썼다.
 *
 * 지금 동작: 날짜로 이동, 반복 일정(참고 앱에 없는 우리 항목), 설정, 로그아웃.
 * 창 위치·크기, 창 숨기기, 종료는 데스크톱 창에서만 켜진다. 나머지는 해당 단계에서 채운다.
 * (참고 앱에 있던 '예약된 작업 숨기기', '프린트', '기능 소개', '제품 정보'는 필요 없어서 뺐다)
 * 바깥을 누르거나 Esc 를 누르면 닫힌다.
 */
export function OptionsMenu({ month, onJump, onAdjustWindow, onOpenRecurrences, onOpenSettings, onClose }: Props) {
  const [jumping, setJumping] = useState(false) // '날짜로 이동' 입력칸을 펼쳤는지

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  /** 데스크톱 창에서만 되는 항목. 브라우저에서는 회색으로 둔다 */
  const windowOnly = (action: () => void): Pick<Item, 'onSelect' | 'disabledReason'> =>
    isDesktop
      ? {
          onSelect: () => {
            onClose()
            action()
          },
        }
      : { disabledReason: '데스크톱 창에서 쓸 수 있어요' }

  const groups: Item[][] = [
    [
      { label: '검색', icon: <SearchIcon />, later: '검색 기능 단계' },
      { label: '날짜로 이동', onSelect: () => setJumping((v) => !v) },
      {
        label: '반복 일정',
        icon: <RepeatIcon />,
        onSelect: () => {
          onClose()
          onOpenRecurrences()
        },
      },
    ],
    [
      { label: '창 위치·크기', icon: <WindowIcon />, ...windowOnly(onAdjustWindow) },
      { label: '창 숨기기', ...windowOnly(() => void desktop.hide()) },
      { label: '내보내기', later: '데이터를 파일로 저장 (백업)' },
      { label: '불러오기', later: '파일에서 데이터 복원' },
    ],
    [
      {
        label: '설정',
        icon: <SettingsIcon />,
        onSelect: () => {
          onClose()
          onOpenSettings()
        },
      },
      { label: '계정', later: '동기화 기능 단계' },
      { label: '로그아웃', onSelect: () => void logout() },
    ],
    [{ label: '종료', icon: <PowerIcon />, ...windowOnly(() => void desktop.quit()) }],
  ]

  return (
    <>
      <div className="options-backdrop" onMouseDown={onClose} />
      <div className="options-menu" role="menu" aria-label="옵션">
        {groups.map((group, g) => (
          <ul key={g} className="menu-group">
            {group.map((item) => (
              <li key={item.label}>
                <button
                  className="menu-item"
                  role="menuitem"
                  disabled={!item.onSelect}
                  title={item.later ? `준비 중 (${item.later})` : item.disabledReason}
                  onClick={item.onSelect}
                >
                  <span className="menu-icon">{item.icon}</span>
                  {item.label}
                </button>

                {/*
                  날짜로 이동: 브라우저 기본 '연-월' 입력칸. Enter 나 [이동] 을 눌러야 이동한다
                  (값이 바뀔 때마다 이동하면 연도를 한 자리씩 칠 때 0002년 같은 곳으로 튄다)
                */}
                {item.label === '날짜로 이동' && jumping && (
                  <form
                    className="menu-jump"
                    onSubmit={(e) => {
                      e.preventDefault()
                      const value = new FormData(e.currentTarget).get('month')
                      const [y, m] = String(value ?? '').split('-').map(Number)
                      if (!y || !m) return // 비었거나 덜 입력됨
                      onJump(new Date(y, m - 1, 1))
                      onClose()
                    }}
                  >
                    <input
                      name="month"
                      type="month"
                      autoFocus
                      aria-label="이동할 연월"
                      defaultValue={`${month.getFullYear()}-${String(month.getMonth() + 1).padStart(2, '0')}`}
                    />
                    <button type="submit">이동</button>
                  </form>
                )}
              </li>
            ))}
          </ul>
        ))}
      </div>
    </>
  )
}
