import { desktop, isDesktop } from './desktop'

/**
 * 리프레시 토큰을 앱을 꺼도 남는 곳에 둔다.
 * - 데스크톱 창: Windows 자격 증명 관리자 (Rust 쪽 token_store.rs)
 * - 브라우저: 안전하게 둘 곳이 없어서 저장하지 않는다 → 새로 고침하면 다시 로그인
 *
 * 저장에 실패해도 쓰던 로그인은 계속되므로 오류를 화면에 띄우지 않는다 (다음에 켤 때 다시 로그인하게 된다).
 */
export const tokenStore = {
  async load(): Promise<string | null> {
    if (!isDesktop) return null
    return desktop.loadRefreshToken().catch((e) => {
      console.warn('저장된 로그인을 읽지 못했습니다', e)
      return null
    })
  },

  save: (token: string) => enqueue(() => desktop.saveRefreshToken(token)),
  clear: () => enqueue(() => desktop.deleteRefreshToken()),
}

/** 부른 순서대로 하나씩 처리한다. 순서가 바뀌면 옛 토큰이 남거나, 로그아웃했는데 토큰이 다시 저장될 수 있다 */
let last: Promise<void> = Promise.resolve()

function enqueue(write: () => Promise<void>): void {
  if (!isDesktop) return
  last = last.then(write).catch((e) => console.warn('로그인을 저장하지 못했습니다', e))
}
