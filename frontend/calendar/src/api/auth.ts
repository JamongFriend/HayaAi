import { tokenStore } from '../lib/tokenStore'
import { ApiError, readBody, send } from './http'

/*
 * 로그인 상태와 토큰. 백엔드 AuthController(/api/auth)와 대응한다.
 *
 * 쓰는 동안은 메모리(이 파일의 변수)에 두고, 리프레시 토큰만 OS 보안 저장소에도 넣어 다음에 켤 때 이어서 쓴다 (lib/tokenStore.ts).
 * localStorage 는 암호화되지 않은 채 파일로 남아서 쓰지 않는다.
 */

/** 로그인·갱신 응답 (LoginResponse) 중 화면이 쓰는 것 */
interface Tokens {
  accessToken: string // 30분. 요청마다 붙인다
  refreshToken: string // 60일. 갱신할 때마다 새 값으로 바뀐다 (옛 값을 다시 보내면 서버가 도난으로 보고 로그인을 끊는다)
}

/**
 * - starting: 저장된 로그인이 있는지 확인하는 중
 * - reconnecting: 저장된 로그인은 있는데 서버에 닿지 못해서 다시 시도하는 중
 * - loggedOut: 로그인한 적 없거나 직접 로그아웃했다 → 로그인 화면만
 * - loggedIn
 * - expired: 쓰던 중에 로그인이 끊겼다 → 달력은 그대로 두고 위에 로그인 창 (편집하던 내용을 지키려고)
 */
export type AuthStatus = 'starting' | 'reconnecting' | 'loggedOut' | 'loggedIn' | 'expired'

/** 켤 때 서버에 닿지 못하면 이만큼 쉬고 다시 시도한다 */
const RECONNECT_DELAY_MS = 5_000

let status: AuthStatus = 'starting'
let tokens: Tokens | null = null // loggedIn 일 때만 있다
let refreshing: Promise<Tokens | null> | null = null // 진행 중인 갱신

const listeners = new Set<() => void>()

function change(nextStatus: AuthStatus, nextTokens: Tokens | null) {
  status = nextStatus
  tokens = nextTokens
  for (const listener of [...listeners]) listener()
}

function enter(next: Tokens) {
  tokenStore.save(next.refreshToken)
  change('loggedIn', next)
}

function leave(nextStatus: 'loggedOut' | 'expired') {
  tokenStore.clear()
  change(nextStatus, null)
}

/** 상태가 바뀌면 부른다. 돌려준 함수를 부르면 그만 듣는다 (React useSyncExternalStore 형식) */
export function subscribeAuth(listener: () => void): () => void {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

export function getAuthStatus(): AuthStatus {
  return status
}

function post(path: string, body: object): Promise<Response> {
  return send(path, { method: 'POST', body: JSON.stringify(body) })
}

/**
 * 앱을 켤 때 한 번. 저장해 둔 리프레시 토큰으로 로그인을 이어 간다.
 * 서버가 거절(401)했을 때만 토큰을 버린다. PC 를 켠 직후에는 네트워크가 늦을 수 있으므로, 닿지 못하면 될 때까지 다시 시도한다.
 */
export async function restoreLogin(): Promise<void> {
  const saved = await tokenStore.load()
  if (!saved) return change('loggedOut', null)

  for (;;) {
    try {
      const next = await requestRefresh(saved)
      return next ? enter(next) : leave('loggedOut')
    } catch {
      change('reconnecting', null)
      await new Promise((resolve) => setTimeout(resolve, RECONNECT_DELAY_MS))
    }
  }
}

/** 실패하면 ApiError: 401(아이디·비밀번호 틀림), 429(시도가 너무 많음). 문구는 서버가 준다 */
export async function login(userId: string, password: string): Promise<void> {
  const res = await post('/api/auth/login', { userId, password })
  enter(await readBody<Tokens>(res))
}

/** 로그아웃. 화면에서는 바로 로그아웃되고, 서버의 리프레시 토큰 폐기는 뒤이어 요청한다 */
export async function logout(): Promise<void> {
  const last = tokens
  const inFlight = refreshing
  leave('loggedOut')
  if (!last) return

  try {
    // 갱신 중이었다면 그 결과로 나온 새 토큰을 보낸다
    const rotated = await inFlight?.catch(() => null)
    await post('/api/auth/logout', { refreshToken: (rotated ?? last).refreshToken })
  } catch {
    // 서버에 닿지 못해도 이 기기에서는 토큰을 버렸으므로 로그아웃된 것이다
  }
}

/**
 * 로그인이 필요한 요청. 캘린더 API 는 모두 이 함수를 거친다.
 *
 * 401 이 오면 토큰을 갱신하고 같은 요청을 한 번 더 보낸다. 401 은 서버가 컨트롤러까지 가지 않고 거절한 것이라
 * 저장 요청을 다시 보내도 두 번 저장되지 않는다.
 * 만료 시각(expiresAt)을 보고 미리 갱신하지 않는 이유: PC 시계가 틀리면 판단도 틀린다. 401 은 서버 기준이라 늘 맞다.
 */
export async function authorizedFetch(path: string, init?: RequestInit): Promise<Response> {
  const used = await currentTokens()
  const res = await send(path, init, used.accessToken)
  if (res.status !== 401) return res

  // 내가 쓴 토큰이 아직 현재 토큰일 때만 갱신한다 (그 사이 다른 요청이 이미 갱신했으면 새 토큰으로 다시 보내기만)
  if (tokens === used) await refresh(used)
  return send(path, init, (await currentTokens()).accessToken)
}

/** 지금 쓸 토큰. 로그인이 끊긴 상태면 다시 로그인할 때까지 기다린다 → 저장하던 요청이 로그인 후에 이어진다 */
async function currentTokens(): Promise<Tokens> {
  if (status === 'expired') {
    await new Promise<void>((resolve) => {
      const stop = subscribeAuth(() => {
        if (status === 'expired') return
        stop()
        resolve()
      })
    })
  }
  if (!tokens) throw new ApiError(401, '로그아웃되었어요.')
  return tokens
}

/**
 * 갱신은 한 번에 하나만. 달력은 여러 요청을 동시에 보내서 401 도 동시에 온다.
 * 각자 갱신하면 두 번째는 "이미 사용한 토큰"이 되어 서버가 로그인을 통째로 끊는다 → 진행 중인 갱신을 같이 기다린다.
 */
function refresh(used: Tokens): Promise<Tokens | null> {
  if (!refreshing) {
    const started = requestRefresh(used.refreshToken)
      .then((next) => {
        // 기다리는 동안 로그아웃했으면 상태를 되돌리지 않는다
        if (tokens === used) {
          if (next) enter(next)
          else leave('expired')
        }
        return next
      })
      .finally(() => {
        if (refreshing === started) refreshing = null
      })
    refreshing = started
  }
  return refreshing
}

/** 서버가 거절(401)하면 null = 로그인이 끊겼다. 연결 실패·서버 오류면 예외 = 토큰은 아직 쓸 수 있다 (나중에 다시 시도) */
async function requestRefresh(refreshToken: string): Promise<Tokens | null> {
  const res = await post('/api/auth/refresh', { refreshToken })
  return res.status === 401 ? null : readBody<Tokens>(res)
}
