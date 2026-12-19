import { isDesktop } from './desktop'

/**
 * API 서버 주소. 요청 주소 앞에 붙인다.
 * - 브라우저: 서버가 화면도 주므로 같은 주소 → 비워 둔다
 * - 앱: 화면이 앱 안에 있어서 서버 주소를 알아야 한다. 기본값은 앱이 이 PC 에서 켜는 서버(desktop/calendar 의 server.rs PORT).
 *   원격 서버로 바꿀 때는 빌드할 때 환경변수로: VITE_SERVER_URL=https://...
 *   (서버의 haya.auth.cors.allowed-origins 에 앱 화면의 주소 http://tauri.localhost 가 있어야 한다)
 */
export const SERVER_URL: string = isDesktop ? (import.meta.env.VITE_SERVER_URL ?? 'http://127.0.0.1:18080') : ''
