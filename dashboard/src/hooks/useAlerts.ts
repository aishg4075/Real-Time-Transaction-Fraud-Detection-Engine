import { useState, useEffect, useCallback } from 'react'
import { getAlerts } from '../api/alerts'
import type { AlertSummary, PagedResponse, RiskLevel, AlertStatus } from '../types'

interface UseAlertsOptions {
  initialPage?: number
  initialSize?: number
}

export function useAlerts(options: UseAlertsOptions = {}) {
  const { initialPage = 0, initialSize = 20 } = options

  const [data, setData] = useState<PagedResponse<AlertSummary> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState(initialPage)
  const [size] = useState(initialSize)
  const [statusFilter, setStatusFilter] = useState<AlertStatus | undefined>(undefined)
  const [riskLevelFilter, setRiskLevelFilter] = useState<RiskLevel | undefined>(undefined)

  const fetchAlerts = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const result = await getAlerts({
        status: statusFilter,
        riskLevel: riskLevelFilter,
        page,
        size,
      })
      setData(result)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to fetch alerts')
    } finally {
      setLoading(false)
    }
  }, [page, size, statusFilter, riskLevelFilter])

  useEffect(() => {
    fetchAlerts()
  }, [fetchAlerts])

  const nextPage = useCallback(() => {
    if (data && page < data.totalPages - 1) {
      setPage((p) => p + 1)
    }
  }, [data, page])

  const prevPage = useCallback(() => {
    if (page > 0) {
      setPage((p) => p - 1)
    }
  }, [page])

  const goToPage = useCallback((p: number) => {
    setPage(p)
  }, [])

  return {
    alerts: data?.content ?? [],
    totalElements: data?.totalElements ?? 0,
    totalPages: data?.totalPages ?? 0,
    page,
    size,
    loading,
    error,
    statusFilter,
    riskLevelFilter,
    setStatusFilter,
    setRiskLevelFilter,
    nextPage,
    prevPage,
    goToPage,
    refetch: fetchAlerts,
  }
}
