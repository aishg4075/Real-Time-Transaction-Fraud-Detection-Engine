import { useState, useEffect, useRef } from 'react'
import type { AlertSummary } from '../types'

const MAX_ALERTS = 50
const INITIAL_RETRY_MS = 1000
const MAX_RETRY_MS = 30000

export function useSse() {
  const [alerts, setAlerts] = useState<AlertSummary[]>([])
  const [connected, setConnected] = useState(false)
  const eventSourceRef = useRef<EventSource | null>(null)
  const retryDelayRef = useRef(INITIAL_RETRY_MS)
  const retryTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null)
  const connectRef = useRef<() => void>(() => {})

  useEffect(() => {
    const doConnect = () => {
      if (eventSourceRef.current) {
        eventSourceRef.current.close()
      }

      const token = localStorage.getItem('token')
      const url = token
        ? `/api/stream/alerts?token=${encodeURIComponent(token)}`
        : '/api/stream/alerts'

      const es = new EventSource(url)
      eventSourceRef.current = es

      es.onopen = () => {
        setConnected(true)
        retryDelayRef.current = INITIAL_RETRY_MS
      }

      es.addEventListener('alert', (event: MessageEvent) => {
        try {
          const alert: AlertSummary = JSON.parse(event.data)
          setAlerts((prev) => {
            const updated = [alert, ...prev.filter((a) => a.id !== alert.id)]
            return updated.slice(0, MAX_ALERTS)
          })
        } catch {
          // ignore malformed events
        }
      })

      es.onerror = () => {
        setConnected(false)
        es.close()
        eventSourceRef.current = null

        const delay = retryDelayRef.current
        retryDelayRef.current = Math.min(delay * 2, MAX_RETRY_MS)

        retryTimerRef.current = setTimeout(() => {
          connectRef.current()
        }, delay)
      }
    }

    connectRef.current = doConnect
    doConnect()

    return () => {
      if (eventSourceRef.current) {
        eventSourceRef.current.close()
        eventSourceRef.current = null
      }
      if (retryTimerRef.current) {
        clearTimeout(retryTimerRef.current)
        retryTimerRef.current = null
      }
    }
  }, [])

  return { alerts, connected }
}
