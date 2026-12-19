// 요청 보내기와 오류 형식. 로그인(auth.ts)과 캘린더 API(calendarApi.ts)가 함께 쓴다.

import { SERVER_URL } from '../lib/server'

/** 서버 오류 (RFC 9457 Problem Details) 를 담는 예외 */
export class ApiError extends Error {
  readonly status: number // 서버에 닿지 못했으면 0

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

/** 화면에 보일 오류 문장 */
export function errorMessage(e: unknown): string {
  if (e instanceof ApiError) return e.message
  return '알 수 없는 오류가 발생했어요.'
}

/** 요청 한 번. accessToken 이 있으면 Authorization 헤더를 붙인다 */
export async function send(path: string, init?: RequestInit, accessToken?: string): Promise<Response> {
  const headers: Record<string, string> = {}
  if (init?.body) headers['Content-Type'] = 'application/json'
  if (accessToken) headers['Authorization'] = `Bearer ${accessToken}`
  try {
    return await fetch(SERVER_URL + path, { ...init, headers })
  } catch {
    throw new ApiError(0, '서버에 연결할 수 없어요. 캘린더 서버가 실행 중인지 확인해 주세요.')
  }
}

/** 응답 본문을 꺼낸다. 실패 응답이면 ApiError. 서버는 오류를 { title, status, detail } 형식으로 돌려준다 */
export async function readBody<T>(res: Response): Promise<T> {
  if (!res.ok) {
    const problem = await res.json().catch(() => null)
    throw new ApiError(res.status, problem?.detail ?? `요청 실패 (${res.status})`)
  }
  return res.status === 204 ? (undefined as T) : res.json()
}
