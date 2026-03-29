import { renderHook } from '@testing-library/react'
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { useSse } from '../hooks/useSse'

class MockEventSource {
  url: string
  onopen: (() => void) | null = null
  onerror: (() => void) | null = null
  listeners: Record<string, ((event: MessageEvent) => void)[]> = {}

  constructor(url: string) {
    this.url = url
    MockEventSource.instances.push(this)
  }

  addEventListener(type: string, listener: (event: MessageEvent) => void) {
    if (!this.listeners[type]) {
      this.listeners[type] = []
    }
    this.listeners[type].push(listener)
  }

  close = vi.fn()

  static instances: MockEventSource[] = []
  static reset() {
    MockEventSource.instances = []
  }
}

describe('useSse', () => {
  beforeEach(() => {
    MockEventSource.reset()
    vi.stubGlobal('EventSource', MockEventSource)
  })

  it('returns empty alerts initially', () => {
    const { result } = renderHook(() => useSse())
    expect(result.current.alerts).toEqual([])
    expect(result.current.connected).toBe(false)
  })

  it('handles connection errors gracefully', () => {
    vi.useFakeTimers()

    const { result } = renderHook(() => useSse())

    // Simulate a connection error on the EventSource
    const es = MockEventSource.instances[0]
    if (es?.onerror) {
      es.onerror()
    }

    // After error, connected should be false and alerts still empty
    expect(result.current.connected).toBe(false)
    expect(result.current.alerts).toEqual([])
    expect(es.close).toHaveBeenCalled()

    vi.useRealTimers()
  })
})
