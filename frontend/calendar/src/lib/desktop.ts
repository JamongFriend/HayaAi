import { invoke, isTauri } from '@tauri-apps/api/core'
import { getCurrentWindow } from '@tauri-apps/api/window'

/**
 * 데스크톱 창(desktop/calendar, Tauri)에 부탁하는 일. 브라우저로 열었을 때는 쓸 수 없으므로 isDesktop 으로 먼저 확인한다.
 * 일정·설정은 여기를 거치지 않는다 (늘 api/calendarApi.ts → Spring Boot).
 */
export const isDesktop = isTauri()

/** 창 가장자리·모서리 방향 */
export type ResizeDirection = 'North' | 'South' | 'East' | 'West' | 'NorthEast' | 'NorthWest' | 'SouthEast' | 'SouthWest'

/** 이 PC 에 설치된 글꼴 (Rust 쪽 fonts.rs) */
export interface InstalledFont {
  name: string
  korean: boolean // 한글을 그릴 수 있는지
}

export const desktop = {
  /** 위치·크기 바꾸기 시작/끝. 끝낼 때 위치가 저장된다 */
  setAdjusting: (adjusting: boolean) => invoke<void>('set_adjusting', { adjusting }),

  /** Windows 에 로그인하면 자동으로 켜지는지. Windows 에 등록된 상태를 그대로 묻는다 (DB 에 저장하지 않음) */
  getAutostart: () => invoke<boolean>('get_autostart'),
  setAutostart: (enabled: boolean) => invoke<void>('set_autostart', { enabled }),

  /** 설치된 글꼴 (한글 글꼴 먼저) */
  listFonts: () => invoke<InstalledFont[]>('list_fonts'),

  /** 리프레시 토큰 보관 (Windows 자격 증명 관리자). 직접 부르지 말고 lib/tokenStore.ts 를 쓴다 */
  loadRefreshToken: () => invoke<string | null>('load_refresh_token'),
  saveRefreshToken: (token: string) => invoke<void>('save_refresh_token', { token }),
  deleteRefreshToken: () => invoke<void>('delete_refresh_token'),

  /** 숨기기. 트레이 아이콘을 누르면 다시 보인다 */
  hide: () => invoke<void>('hide_window'),

  /** 캘린더와 서버를 끝낸다 */
  quit: () => invoke<void>('quit'),

  /** 마우스를 누른 채로 부르면, 뗄 때까지 창이 마우스를 따라온다 (Windows 가 처리). 떼면 위치가 저장된다 */
  startMoving: () => invoke<void>('move_window'),

  /** 마우스 위치에 Windows 바탕화면의 우클릭 메뉴를 연다 */
  openDesktopMenu: () => invoke<void>('open_desktop_menu'),

  /** 창 크기 바꾸기. setAdjusting(true) 인 동안에만 된다 */
  startResizing: (direction: ResizeDirection) => getCurrentWindow().startResizeDragging(direction),
}
