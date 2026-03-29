import { useState, useEffect } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { getAlertDetail, updateAlertStatus, assignAlert } from '../api/alerts'
import { useAuth } from '../hooks/useAuth'
import RiskBadge from '../components/RiskBadge'
import type { AlertDetail as AlertDetailType, AlertStatus } from '../types'

const STATUS_OPTIONS: AlertStatus[] = [
  'OPEN',
  'INVESTIGATING',
  'CONFIRMED_FRAUD',
  'FALSE_POSITIVE',
  'DISMISSED',
]

function ruleColor(rule: string): string {
  if (/COUNTRY|CROSS_BORDER/i.test(rule)) return 'bg-high/10 border-high/20 text-high'
  if (/AMOUNT/i.test(rule)) return 'bg-critical/10 border-critical/20 text-critical'
  if (/VELOCITY|RAPID/i.test(rule)) return 'bg-medium/10 border-medium/20 text-medium'
  return 'bg-accent/10 border-accent/20 text-accent'
}

function severityBarColor(pct: number): string {
  if (pct >= 80) return 'var(--color-critical)'
  if (pct >= 60) return 'var(--color-high)'
  if (pct >= 40) return 'var(--color-medium)'
  return 'var(--color-low)'
}

function scoreBarClass(pct: number): string {
  if (pct >= 80) return 'bg-critical'
  if (pct >= 60) return 'bg-high'
  if (pct >= 40) return 'bg-medium'
  return 'bg-low'
}

export default function AlertDetail() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const { isAdmin, user } = useAuth()

  const [alert, setAlert] = useState<AlertDetailType | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [statusUpdating, setStatusUpdating] = useState(false)
  const [assignUpdating, setAssignUpdating] = useState(false)

  useEffect(() => {
    if (!id) return

    async function fetchAlert() {
      setLoading(true)
      try {
        const data = await getAlertDetail(id!)
        setAlert(data)
        setError(null)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load alert')
      } finally {
        setLoading(false)
      }
    }
    fetchAlert()
  }, [id])

  async function handleStatusChange(newStatus: AlertStatus) {
    if (!id || !alert) return
    setStatusUpdating(true)
    try {
      await updateAlertStatus(id, newStatus)
      setAlert({ ...alert, status: newStatus })
    } catch {
      // Error handling
    } finally {
      setStatusUpdating(false)
    }
  }

  async function handleAssign() {
    if (!id || !alert || !user) return
    setAssignUpdating(true)
    try {
      await assignAlert(id, user.username)
      setAlert({ ...alert, assignedTo: user.username })
    } catch {
      // Error handling
    } finally {
      setAssignUpdating(false)
    }
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <div>
          <div className="skeleton h-4 w-24 mb-2" />
          <div className="skeleton h-7 w-48" />
          <div className="skeleton h-4 w-64 mt-2" />
        </div>
        <div className="skeleton h-48 w-full" />
        <div className="skeleton h-40 w-full" />
        <div className="skeleton h-32 w-full" />
        <div className="skeleton h-32 w-full" />
        <div className="skeleton h-32 w-full" />
      </div>
    )
  }

  if (error || !alert) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="bg-critical-bg border border-critical-border rounded-lg p-6 text-center">
          <p className="text-critical font-medium">Error loading alert</p>
          <p className="text-critical/70 text-sm mt-1">{error ?? 'Alert not found'}</p>
          <button
            onClick={() => navigate('/alerts')}
            className="mt-4 px-4 py-2 rounded-lg border border-border-active bg-transparent text-text-secondary text-sm font-medium hover:bg-bg-elevated hover:text-text-primary transition-all cursor-pointer"
          >
            Back to Alerts
          </button>
        </div>
      </div>
    )
  }

  const tx = alert.transaction
  const formattedAmount = new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: tx.currency || 'USD',
  }).format(tx.amount)

  // Get top 5 features sorted by value
  const topFeatures = Object.entries(alert.featureSummary)
    .sort(([, a], [, b]) => b - a)
    .slice(0, 5)

  // Risk score as percentage for the bar
  const riskPct = Math.min(alert.riskScore * 100, 100)
  const mlPct = Math.min(alert.mlScore * 100, 100)

  const scoreColor = severityBarColor(riskPct)

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <button
            onClick={() => navigate('/alerts')}
            className="text-sm text-text-muted hover:text-text-primary transition-colors mb-2 cursor-pointer"
          >
            &larr; Back to Alerts
          </button>
          <h1 className="text-xl font-semibold text-text-primary flex items-center gap-3">
            Alert Detail
            <RiskBadge level={alert.riskLevel} />
          </h1>
          <p className="text-text-muted mt-1 font-mono text-sm">{alert.id}</p>
        </div>

        {/* Admin actions */}
        {isAdmin && (
          <div className="flex items-center gap-3">
            <div>
              <label htmlFor="status-change" className="block text-xs font-medium text-text-muted mb-1">
                Status
              </label>
              <select
                id="status-change"
                value={alert.status}
                onChange={(e) => handleStatusChange(e.target.value as AlertStatus)}
                disabled={statusUpdating}
                className="rounded-md border border-border-subtle bg-bg-primary px-3 py-2 text-sm text-text-secondary font-mono focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent disabled:opacity-50"
              >
                {STATUS_OPTIONS.map((s) => (
                  <option key={s} value={s}>
                    {s.replace(/_/g, ' ')}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-text-muted mb-1">Assign</label>
              <button
                onClick={handleAssign}
                disabled={assignUpdating || alert.assignedTo === user?.username}
                className="rounded-md border border-border-active bg-transparent px-4 py-2 text-sm font-medium text-text-secondary hover:bg-bg-elevated hover:text-text-primary disabled:opacity-40 disabled:cursor-not-allowed transition-all cursor-pointer"
              >
                {alert.assignedTo === user?.username ? 'Assigned to you' : 'Assign to me'}
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Transaction Info Card */}
      <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
        <h2 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">Transaction Information</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          <InfoItem label="Amount" value={formattedAmount} />
          <InfoItem label="Merchant" value={tx.merchantName} />
          <InfoItem label="Channel" value={tx.channel} />
          <InfoItem label="Location" value={`${tx.city}, ${tx.country}`} />
          <InfoItem label="Card Type" value={tx.cardType} />
          <InfoItem label="International" value={tx.isInternational ? 'Yes' : 'No'} />
          <InfoItem label="Transaction ID" value={tx.transactionId} mono />
          <InfoItem label="User Reference" value={tx.userRef} mono />
          <InfoItem label="Timestamp" value={new Date(tx.timestamp).toLocaleString()} />
        </div>
      </div>

      {/* Risk Assessment */}
      <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
        <h2 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">Risk Assessment</h2>
        <div className="flex items-start gap-6">
          {/* SVG Circle Gauge */}
          <div className="flex-shrink-0">
            <svg viewBox="0 0 120 120" className="w-28 h-28">
              <circle cx="60" cy="60" r="50" fill="none" stroke="var(--color-border-subtle)" strokeWidth="8" />
              <circle
                cx="60"
                cy="60"
                r="50"
                fill="none"
                stroke={scoreColor}
                strokeWidth="8"
                strokeDasharray={`${riskPct * 3.14} 314`}
                strokeLinecap="round"
                transform="rotate(-90 60 60)"
              />
              <text x="60" y="56" textAnchor="middle" fill="var(--color-text-primary)" fontSize="24" fontFamily="JetBrains Mono" fontWeight="bold">
                {Math.round(riskPct)}
              </text>
              <text x="60" y="72" textAnchor="middle" fill="var(--color-text-muted)" fontSize="10">
                RISK SCORE
              </text>
            </svg>
          </div>

          {/* Score Bars */}
          <div className="flex-1 space-y-4">
            <div>
              <div className="flex items-center justify-between mb-1">
                <span className="text-sm text-text-muted">Combined Risk Score</span>
                <span className="text-sm font-semibold text-text-primary">{(alert.riskScore * 100).toFixed(1)}%</span>
              </div>
              <div className="h-3 bg-border-subtle rounded-full overflow-hidden">
                <div
                  className={`h-full rounded-full transition-all ${scoreBarClass(riskPct)}`}
                  style={{ width: `${riskPct}%` }}
                />
              </div>
            </div>

            <div>
              <div className="flex items-center justify-between mb-1">
                <span className="text-sm text-text-muted">ML Score</span>
                <span className="text-sm font-semibold text-text-primary">{(alert.mlScore * 100).toFixed(1)}%</span>
              </div>
              <div className="h-3 bg-border-subtle rounded-full overflow-hidden">
                <div
                  className={`h-full rounded-full transition-all ${scoreBarClass(mlPct)}`}
                  style={{ width: `${mlPct}%` }}
                />
              </div>
            </div>

            <div className="flex items-center justify-between pt-2 border-t border-border-subtle">
              <span className="text-sm text-text-muted">Priority Rank</span>
              <span className="font-mono text-xl font-bold text-text-primary">#{alert.priorityRank}</span>
            </div>
          </div>
        </div>
      </div>

      {/* Triggered Rules */}
      {alert.ruleFlags.length > 0 && (
        <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
          <h2 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">Triggered Rules</h2>
          <div className="flex flex-wrap gap-2">
            {alert.ruleFlags.map((rule) => (
              <span
                key={rule}
                className={`inline-flex items-center px-3 py-1.5 rounded-lg border text-sm font-medium ${ruleColor(rule)}`}
              >
                {rule}
              </span>
            ))}
          </div>
        </div>
      )}

      {/* Context Summary */}
      {alert.contextSummary && (
        <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
          <h2 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">Context Summary</h2>
          <div className="border-l-[3px] border-accent bg-accent-muted/50 p-4 rounded-r-lg">
            <p className="text-text-primary text-sm leading-relaxed whitespace-pre-wrap">
              {alert.contextSummary}
            </p>
          </div>
        </div>
      )}

      {/* Feature Highlights */}
      {topFeatures.length > 0 && (
        <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
          <h2 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">Top Feature Highlights</h2>
          <div className="space-y-3">
            {topFeatures.map(([name, value]) => {
              const featurePct = Math.min(value * 100, 100)
              return (
                <div key={name} className="flex items-center justify-between">
                  <span className="text-sm text-text-muted font-mono">{name}</span>
                  <div className="flex items-center gap-3">
                    <div className="w-40 h-2 bg-border-subtle rounded-full overflow-hidden">
                      <div
                        className="h-full rounded-full"
                        style={{
                          width: `${featurePct}%`,
                          backgroundColor: severityBarColor(featurePct),
                        }}
                      />
                    </div>
                    <span className="text-sm font-semibold text-text-primary w-16 text-right">
                      {value.toFixed(3)}
                    </span>
                  </div>
                </div>
              )
            })}
          </div>
        </div>
      )}

      {/* Meta */}
      <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
        <h2 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">Alert Meta</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <InfoItem label="Status" value={alert.status.replace(/_/g, ' ')} />
          <InfoItem label="Assigned To" value={alert.assignedTo ?? 'Unassigned'} />
          <InfoItem label="Created At" value={new Date(alert.createdAt).toLocaleString()} />
          {alert.reviewedAt && (
            <InfoItem label="Reviewed At" value={new Date(alert.reviewedAt).toLocaleString()} />
          )}
          {alert.reviewedBy && <InfoItem label="Reviewed By" value={alert.reviewedBy} />}
        </div>
      </div>
    </div>
  )
}

function InfoItem({ label, value, mono }: { label: string; value: string; mono?: boolean }) {
  return (
    <div>
      <p className="text-xs font-medium text-text-muted uppercase tracking-wider">{label}</p>
      <p className={`mt-1 text-sm text-text-primary ${mono ? 'font-mono' : ''}`}>{value}</p>
    </div>
  )
}
