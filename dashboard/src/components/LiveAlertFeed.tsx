import { useSse } from '../hooks/useSse'
import RiskBadge from './RiskBadge'
import type { AlertSummary } from '../types'

const RISK_COLORS: Record<string, string> = {
  CRITICAL: '#ef4444',
  HIGH: '#f97316',
  MEDIUM: '#eab308',
  LOW: '#22c55e',
}

function timeAgo(dateStr: string): string {
  const now = Date.now()
  const then = new Date(dateStr).getTime()
  const diffMs = now - then
  if (isNaN(diffMs) || diffMs < 0) return 'just now'

  const seconds = Math.floor(diffMs / 1000)
  if (seconds < 60) return `${seconds}s ago`
  const minutes = Math.floor(seconds / 60)
  if (minutes < 60) return `${minutes}m ago`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}h ago`
  const days = Math.floor(hours / 24)
  return `${days}d ago`
}

interface LiveAlertFeedProps {
  fallbackAlerts?: AlertSummary[]
}

export default function LiveAlertFeed({ fallbackAlerts = [] }: LiveAlertFeedProps) {
  const { alerts: sseAlerts, connected } = useSse()

  const alerts = sseAlerts.length > 0 ? sseAlerts : fallbackAlerts
  const displayAlerts = alerts.slice(0, 10)

  return (
    <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-sm font-semibold text-text-secondary uppercase tracking-wider">
          Live Alert Feed
        </h3>
        <div className="flex items-center gap-2">
          <div
            className={`h-2 w-2 rounded-full ${
              connected ? 'bg-green-400 animate-pulse' : 'bg-accent animate-pulse-glow'
            }`}
          />
          <span className="text-xs text-text-muted">
            {connected ? 'Live' : 'Monitoring...'}
          </span>
        </div>
      </div>

      {/* Scan line */}
      <div className="relative h-px w-full overflow-hidden mb-4">
        <div className="absolute inset-0 bg-gradient-to-r from-transparent via-accent to-transparent animate-scan-line" />
      </div>

      <div className="space-y-2 max-h-96 overflow-y-auto">
        {displayAlerts.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-12 gap-3">
            <svg
              className="h-10 w-10 text-text-muted"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
              strokeWidth={1.5}
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                d="M9 12.75 11.25 15 15 9.75m-3-7.036A11.959 11.959 0 0 1 3.598 6 11.99 11.99 0 0 0 3 9.749c0 5.592 3.824 10.29 9 11.623 5.176-1.332 9-6.03 9-11.622 0-1.31-.21-2.571-.598-3.751h-.152c-3.196 0-6.1-1.248-8.25-3.285Z"
              />
            </svg>
            <p className="text-text-muted text-sm">Awaiting alerts...</p>
          </div>
        ) : (
          displayAlerts.map((alert) => (
            <div
              key={alert.id}
              className="animate-slide-in border-l-[3px] bg-bg-primary/50 p-3 rounded-r-lg hover:bg-bg-elevated/40 transition-colors"
              style={{ borderLeftColor: RISK_COLORS[alert.riskLevel] ?? '#64748b' }}
            >
              <div className="flex items-center justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  <RiskBadge level={alert.riskLevel} />
                  <div className="min-w-0">
                    <p className="font-mono text-sm font-medium text-text-primary truncate">
                      ${alert.amount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </p>
                    <p className="text-text-muted text-xs truncate">{alert.merchantName}</p>
                  </div>
                </div>
                <div className="text-right shrink-0">
                  <p className="text-xs text-text-muted font-mono">
                    {timeAgo(alert.createdAt)}
                  </p>
                </div>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  )
}
