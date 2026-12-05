import { act, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import useCountdown from './useCountdown'

const NOW = new Date('2026-12-05T10:00:00Z')

beforeEach(() => {
  vi.useFakeTimers()
  vi.setSystemTime(NOW)
})

afterEach(() => {
  vi.useRealTimers()
})

describe('useCountdown', () => {
  it('devolve null enquanto não há prazo', () => {
    const { result } = renderHook(() => useCountdown(undefined))

    expect(result.current).toBeNull()
  })

  it('conta os segundos que faltam até ao prazo', () => {
    const { result } = renderHook(() => useCountdown('2026-12-05T10:01:30Z'))

    expect(result.current).toBe(90)

    act(() => {
      vi.advanceTimersByTime(1000)
    })
    expect(result.current).toBe(89)

    act(() => {
      vi.advanceTimersByTime(9000)
    })
    expect(result.current).toBe(80)
  })

  it('para em zero e não fica negativo depois do prazo', () => {
    const { result } = renderHook(() => useCountdown('2026-12-05T10:00:02Z'))

    act(() => {
      vi.advanceTimersByTime(5000)
    })

    expect(result.current).toBe(0)
  })

  it('um prazo já passado dá zero', () => {
    const { result } = renderHook(() => useCountdown('2026-12-05T09:59:00Z'))

    expect(result.current).toBe(0)
  })

  it('recomeça a contar quando o prazo muda', () => {
    const { result, rerender } = renderHook(({ deadline }) => useCountdown(deadline), {
      initialProps: { deadline: '2026-12-05T10:00:10Z' },
    })
    expect(result.current).toBe(10)

    rerender({ deadline: '2026-12-05T10:01:00Z' })

    expect(result.current).toBe(60)
  })
})
