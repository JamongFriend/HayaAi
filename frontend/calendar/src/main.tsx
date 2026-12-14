import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import { isDesktop } from './lib/desktop'

// 데스크톱 창이면 화면 바탕을 비운다 → 투명한 창 뒤로 바탕화면이 보인다 (index.css 의 .desktop)
if (isDesktop) document.documentElement.classList.add('desktop')

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
