import { useRef, useState, type SubmitEvent } from 'react'
import { login } from '../api/auth'
import { errorMessage } from '../api/http'

interface Props {
  expired?: boolean // 쓰던 중에 로그인이 끊겨서 달력 위에 뜬 것인지
}

/** 로그인 화면. 성공하면 AuthGate 가 달력으로 바꾼다 */
export function LoginScreen({ expired = false }: Props) {
  const [error, setError] = useState<string | null>(null)
  const [sending, setSending] = useState(false)
  const passwordInput = useRef<HTMLInputElement>(null)

  async function submit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault()
    if (sending) return
    const form = new FormData(e.currentTarget)
    setSending(true)
    setError(null)
    try {
      await login(String(form.get('userId')).trim(), String(form.get('password')))
    } catch (e) {
      setError(errorMessage(e))
      setSending(false)
      passwordInput.current?.select() // 바로 다시 칠 수 있게
    }
  }

  return (
    // 키 입력이 뒤에 열려 있는 편집 창까지 가지 않게 막는다 (Esc 로 닫히는 등)
    <div className={`login-screen${expired ? ' over-calendar' : ''}`} onKeyDown={(e) => e.stopPropagation()}>
      <form className="login-card" role="dialog" aria-modal="true" aria-labelledby="login-title" onSubmit={submit}>
        <h1 id="login-title">{expired ? '다시 로그인해 주세요' : '캘린더 로그인'}</h1>
        {expired && <p className="login-note">로그인이 만료됐어요. 로그인하면 하던 작업을 이어서 할 수 있어요.</p>}
        <label>
          아이디
          <input name="userId" autoComplete="username" autoCapitalize="none" spellCheck={false} required autoFocus />
        </label>
        <label>
          비밀번호
          <input name="password" type="password" autoComplete="current-password" required ref={passwordInput} />
        </label>
        {error && (
          <p className="login-error" role="alert">
            {error}
          </p>
        )}
        <button type="submit" disabled={sending}>
          {sending ? '로그인 중…' : '로그인'}
        </button>
      </form>
    </div>
  )
}
