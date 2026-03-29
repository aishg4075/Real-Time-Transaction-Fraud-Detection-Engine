import { useState, useEffect, useCallback } from 'react'
import StatsCard from '../components/StatsCard'
import RiskDistributionChart from '../components/RiskDistributionChart'
import ThroughputChart from '../components/ThroughputChart'
import LiveAlertFeed from '../components/LiveAlertFeed'
import { getStats, getRiskDistribution, getThroughput, getRecentAlerts } from '../api/dashboard'
import type { DashboardStats, RiskDistribution, ThroughputPoint, AlertSummary } from '../types'

export default function Dashboard() {
  const [stats, setStats] = useState<DashboardStats | null>(null)
  const [riskDist, setRiskDist] = useState<RiskDistribution[]>([])
  const [throughput, setThroughput] = useState<ThroughputPoint[]>([])
  const [recentAlerts, setRecentAlerts] = useState<AlertSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchData = useCallback(async () => {
    try {
      const [statsData, riskData, throughputData, alertsData] = await Promise.all([
        getStats(),
        getRiskDistribution(),
        getThroughput(),
        getRecentAlerts(),
      ])
      setStats(statsData)
      setRiskDist(riskData)
      setThroughput(throughputData)
      setRecentAlerts(alertsData)
      setError(null)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load dashboard data')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchData()

    // Auto-refresh every 30 seconds
    const interval = setInterval(fetchData, 30_000)
    return () => clearInterval(interval)
  }, [fetchData])

  if (loading) {
    return (
      <div className="space-y-6">
        <div>
          <div className="skeleton h-7 w-40" />
          <div className="skeleton h-4 w-64 mt-2" />
        </div>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
          <div className="skeleton h-20 w-full" />
          <div className="skeleton h-20 w-full" />
          <div className="skeleton h-20 w-full" />
          <div className="skeleton h-20 w-full" />
        </div>
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="skeleton h-80 w-full" />
          <div className="skeleton h-80 w-full" />
        </div>
        <div className="skeleton h-48 w-full" />
      </div>
    )
  }

  if (error) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="bg-critical-bg border border-critical-border rounded-lg p-6 text-center">
          <p className="text-critical font-medium">Error loading dashboard</p>
          <p className="text-critical/70 text-sm mt-1">{error}</p>
          <button
            onClick={fetchData}
            className="mt-4 px-4 py-2 rounded-lg bg-critical-bg text-critical text-sm font-medium hover:bg-critical/20 transition-colors cursor-pointer"
          >
            Retry
          </button>
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-text-primary">Dashboard</h1>
        <p className="text-xs uppercase tracking-wider text-text-muted font-medium mt-1">Real-time fraud detection overview</p>
      </div>

      {/* Stats cards row */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatsCard
          title="Total Transactions"
          value={stats?.totalTransactionsToday.toLocaleString() ?? '0'}
          icon="TX"
        />
        <StatsCard
          title="Active Alerts"
          value={stats?.activeAlerts ?? 0}
          icon="!!"
        />
        <StatsCard
          title="Fraud Rate"
          value={`${(stats?.fraudRate ?? 0).toFixed(2)}%`}
          icon="%"
        />
        <StatsCard
          title="Critical Alerts"
          value={stats?.criticalAlerts ?? 0}
          icon="!!"
          accentColor="var(--color-critical)"
        />
      </div>

      {/* Charts row */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <RiskDistributionChart data={riskDist} />
        <ThroughputChart data={throughput} />
      </div>

      {/* Live feed */}
      <LiveAlertFeed fallbackAlerts={recentAlerts} />
    </div>
  )
}
