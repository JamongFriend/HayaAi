import type { EditSound } from '../api/calendarApi'

/**
 * 짧은 효과음. 음원 파일 없이 브라우저(Web Audio)로 만든다 → 저작권 걱정이 없고 받을 파일도 없다.
 * 음 하나 = 주파수가 from → to 로 변하면서 length 초 동안 사라지는 소리.
 */
interface Tone {
  from: number // Hz
  to: number
  length: number // 초
  delay?: number // 앞 소리보다 늦게 시작 (초)
}

const TONES: Record<Exclude<EditSound, 'NONE'>, Tone[]> = {
  TICK: [{ from: 1800, to: 1200, length: 0.04 }],
  POP: [{ from: 320, to: 760, length: 0.09 }],
  BELL: [
    { from: 880, to: 880, length: 0.35 },
    { from: 1320, to: 1320, length: 0.45, delay: 0.1 },
  ],
}

const VOLUME = 0.2

let context: AudioContext | null = null // 만들 수 있는 개수에 제한이 있어 하나를 계속 쓴다

/** 소리는 덤이라, 재생하지 못해도(브라우저 차단 등) 저장 같은 본래 동작에 영향을 주지 않는다 */
export function playSound(sound: EditSound) {
  if (sound === 'NONE') return
  try {
    context ??= new AudioContext()
    void context.resume().catch(() => {})
    for (const tone of TONES[sound]) playTone(context, tone)
  } catch {
    // 소리를 낼 수 없는 환경
  }
}

function playTone(ctx: AudioContext, { from, to, length, delay = 0 }: Tone) {
  const start = ctx.currentTime + delay
  const oscillator = ctx.createOscillator()
  const gain = ctx.createGain()
  oscillator.frequency.setValueAtTime(from, start)
  oscillator.frequency.exponentialRampToValueAtTime(to, start + length)
  gain.gain.setValueAtTime(VOLUME, start)
  gain.gain.exponentialRampToValueAtTime(0.001, start + length) // 뚝 끊기지 않고 줄어들게
  oscillator.connect(gain).connect(ctx.destination)
  oscillator.start(start)
  oscillator.stop(start + length)
}
