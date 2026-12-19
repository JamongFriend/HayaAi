import { useSyncExternalStore } from 'react'
import { getAuthStatus, subscribeAuth } from '../api/auth'
import App from '../App'
import { LoginScreen } from './LoginScreen'

/**
 * 로그인했을 때만 달력을 보여 준다.
 * 쓰던 중에 로그인이 끊기면(expired) 달력을 없애지 않고 로그인 창을 위에 덮는다 → 편집하던 내용이 남는다.
 * 그동안 달력은 inert 로 눌리지도 포커스되지도 않게 한다.
 */
export function AuthGate() {
  const status = useSyncExternalStore(subscribeAuth, getAuthStatus)

  if (status === 'starting') return null // 잠깐이라 아무것도 보여 주지 않는다 (로그인 화면이 깜박이지 않게)
  if (status === 'reconnecting') {
    return (
      <div className="login-screen">
        <p className="login-card" role="status">
          서버에 연결하지 못했어요. 계속 다시 시도하고 있어요…
        </p>
      </div>
    )
  }
  if (status === 'loggedOut') return <LoginScreen />
  return (
    <>
      <div inert={status === 'expired'}>
        <App />
      </div>
      {status === 'expired' && <LoginScreen expired />}
    </>
  )
}
