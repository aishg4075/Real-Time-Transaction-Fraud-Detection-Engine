import { useNavigate } from 'react-router-dom'
import { useAlerts } from '../hooks/useAlerts'
import AlertTable from '../components/AlertTable'
import type { AlertStatus, RiskLevel } from '../types'

const STATUS_OPTIONS: { value: string; label: string }[] = [
  { value: '', label: 'All Statuses' },
  { value: 'OPEN', label: 'Open' },
  { value: 'INVESTIGATING', label: 'Investigating' },
  { value: 'CONFIRMED_FRAUD', label: 'Confirmed Fraud' },
  { value: 'FALSE_POSITIVE', label: 'False Positive' },
  { value: 'DISMISSED', label: 'Dismissed' },
]

const RISK_OPTIONS: { value: string; label: string }[] = [
  { value: '', label: 'All Risk Levels' },
  { value: 'CRITICAL', label: 'Critical' },
  { value: 'HIGH', label: 'High' },
  { value: 'MEDIUM', label: 'Medium' },
  { value: 'LOW', label: 'Low' },
]

export default function Alerts() {
  const navigate = useNavigate()
  const {
    alerts,
    totalElements,
    totalPages,
    page,
    loading,
    error,
    statusFilter,
    riskLevelFilter,
    setStatusFilter,
    setRiskLevelFilter,
    nextPage,
    prevPage,
  } = useAlerts()

  const pageSize = 20
  const startItem = page * pageSize + 1
  const endItem = Math.min((page + 1) * pageSize, totalElements)

  function handleAlertClick(id: string) {
    navigate(`/alerts/${id}`)
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-text-primary">Alerts</h1>
        <p className="text-text-muted text-xs uppercase tracking-wider font-medium mt-1">
          {totalElements} total alert{totalElements !== 1 ? 's' : ''}
        </p>
      </div>

      {/* Filter bar - inline, no card wrapper */}
      <div className="flex items-center gap-3 mt-4">
        <div>
          <label htmlFor="status-filter" className="block text-xs font-medium text-text-muted mb-1">
            Status
          </label>
          <select
            id="status-filter"
            value={statusFilter ?? ''}
            onChange={(e) =>
              setStatusFilter((e.target.value || undefined) as AlertStatus | undefined)
            }
            className="rounded-md border border-border-subtle bg-bg-primary px-3 py-2 text-sm text-text-secondary font-mono focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent"
          >
            {STATUS_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="risk-filter" className="block text-xs font-medium text-text-muted mb-1">
            Risk Level
          </label>
          <select
            id="risk-filter"
            value={riskLevelFilter ?? ''}
            onChange={(e) =>
              setRiskLevelFilter((e.target.value || undefined) as RiskLevel | undefined)
            }
            className="rounded-md border border-border-subtle bg-bg-primary px-3 py-2 text-sm text-text-secondary font-mono focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent"
          >
            {RISK_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Error state */}
      {error && (
        <div className="bg-critical-bg border border-critical-border rounded-lg p-4">
          <p className="text-critical text-sm">{error}</p>
        </div>
      )}

      {/* Loading state */}
      {loading ? (
        <div className="border border-border-subtle rounded-lg overflow-hidden">
          <div className="skeleton h-12 w-full" />
          <div className="skeleton h-12 w-full" />
          <div className="skeleton h-12 w-full" />
          <div className="skeleton h-12 w-full" />
          <div className="skeleton h-12 w-full" />
        </div>
      ) : (
        <>
          <AlertTable alerts={alerts} onAlertClick={handleAlertClick} />

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-between px-1 py-3">
              <p className="text-text-muted text-xs font-mono">
                Showing {startItem}-{endItem} of {totalElements}
              </p>
              <div className="flex items-center gap-2">
                <button
                  onClick={prevPage}
                  disabled={page === 0}
                  className="rounded-md border border-border-active bg-bg-elevated px-4 py-2 text-sm font-medium text-text-secondary hover:text-text-primary hover:bg-bg-elevated disabled:opacity-40 disabled:cursor-not-allowed transition-colors cursor-pointer"
                >
                  Previous
                </button>
                <button
                  onClick={nextPage}
                  disabled={page >= totalPages - 1}
                  className="rounded-md border border-border-active bg-bg-elevated px-4 py-2 text-sm font-medium text-text-secondary hover:text-text-primary hover:bg-bg-elevated disabled:opacity-40 disabled:cursor-not-allowed transition-colors cursor-pointer"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  )
}
