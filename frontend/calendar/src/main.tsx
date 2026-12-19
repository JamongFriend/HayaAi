import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import { restoreLogin } from './api/auth'
import { AuthGate } from './components/AuthGate'
import { desktop, isDesktop } from './lib/desktop'

// 데스크톱 창이면 화면 바탕을 비운다 → 투명한 창 뒤로 바탕화면이 보인다 (index.css 의 .desktop)
if (isDesktop) {
  document.documentElement.classList.add('desktop')
  // 우클릭은 캘린더가 없는 것처럼: 브라우저 메뉴(뒤로, 새로 고침 등) 대신 바탕화면 메뉴를 연다.
  // 편집 창·설정 창·옵션 메뉴 등이 열려 있을 때는 아무 메뉴도 열지 않는다
  document.addEventListener('contextmenu', (e) => {
    e.preventDefault()
    const popupOpen = document.querySelector('[role="dialog"], [role="menu"]') !== null
    if (!popupOpen) void desktop.openDesktopMenu()
  })
}

void restoreLogin() // 저장된 로그인이 있으면 이어서 쓴다

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <AuthGate />
  </StrictMode>,
)
