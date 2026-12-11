import { useEffect, useState } from 'react'

/**
 * 오늘 날짜 (0시 0분). 자정이 지나면 저절로 다음 날로 바뀐다.
 *
 * 처음 한 번만 계산하면, 앱을 켜 둔 채 날이 바뀌었을 때 머리글과 '오늘' 칸 표시가 어제에 머문다.
 * (바탕화면에 계속 띄워 두는 앱이라 실제로 생기는 문제)
 * 매초 확인하지 않고, 다음 자정까지 남은 시간만큼 타이머 하나를 건다.
 */
export function useToday(): Date {
  const [today, setToday] = useState(startOfToday)

  useEffect(() => {
    const now = new Date()
    const nextMidnight = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1)
    // +1초: 타이머가 자정 직전에 깨어나 같은 날로 다시 계산하는 일을 막는다
    const timer = setTimeout(() => setToday(startOfToday()), nextMidnight.getTime() - now.getTime() + 1000)
    return () => clearTimeout(timer)
  }, [today]) // 날이 바뀌면 다음 자정 타이머를 다시 건다

  return today
}

function startOfToday(): Date {
  const now = new Date()
  return new Date(now.getFullYear(), now.getMonth(), now.getDate())
}
