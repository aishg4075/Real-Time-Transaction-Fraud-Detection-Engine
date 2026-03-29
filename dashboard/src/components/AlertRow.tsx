import type { AlertSummary } from '../types'
import RiskBadge from './RiskBadge'

function timeAgo(dateString: string): string {
  const now = Date.now()
  const then = new Date(dateString).getTime()
  const diffMs = now - then
  const diffSeconds = Math.floor(diffMs / 1000)

  if (diffSeconds < 60) return `${diffSeconds}s ago`
  const diffMinutes = Math.floor(diffSeconds / 60)
  if (diffMinutes < 60) return `${diffMinutes}m ago`
  const diffHours = Math.floor(diffMinutes / 60)
  if (diffHours < 24) return `${diffHours}h ago`
  const diffDays = Math.floor(diffHours / 24)
  return `${diffDays}d ago`
}

const statusDotColors: Record<string, string> = {
  OPEN: 'bg-accent',
  INVESTIGATING: 'bg-purple-400 animate-pulse',
  CONFIRMED_FRAUD: 'bg-critical',
  FALSE_POSITIVE: 'bg-text-muted',
  DISMISSED: 'bg-text-muted',
}

const statusTextColors: Record<string, string> = {
  OPEN: 'text-accent',
  INVESTIGATING: 'text-purple-400',
  CONFIRMED_FRAUD: 'text-critical',
  FALSE_POSITIVE: 'text-text-muted',
  DISMISSED: 'text-text-muted',
}

const scoreBarColors: Record<string, string> = {
  CRITICAL: 'bg-critical',
  HIGH: 'bg-high',
  MEDIUM: 'bg-medium',
  LOW: 'bg-low',
}

interface AlertRowProps {
  alert: AlertSummary
  onClick: (id: string) => void
}

export default function AlertRow({ alert, onClick }: AlertRowProps) {
  const formattedTime = new Date(alert.createdAt).toLocaleString()
  const relativeTime = timeAgo(alert.createdAt)
  const formattedAmount = new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
  }).format(alert.amount)

  const statusLabel = alert.status.replace(/_/g, ' ')
  const scorePercent = Math.min(alert.riskScore * 100, 100)

  return (
    <tr
      onClick={() => onClick(alert.id)}
      className="border-b border-border-subtle hover:bg-bg-elevated hover:border-l-[3px] hover:border-l-accent transition-all duration-150 [&:nth-child(even)]:bg-bg-primary/30 cursor-pointer"
    >
      <td className="px-4 py-3 text-sm text-text-secondary whitespace-nowrap" title={formattedTime}>
        {relativeTime}
      </td>
      <td className="px-4 py-3 text-sm text-text-primary font-mono whitespace-nowrap">
        {alert.transactionId.slice(0, 12)}...
      </td>
      <td className="px-4 py-3 text-sm text-right font-mono font-medium text-text-primary whitespace-nowrap">
        {formattedAmount}
      </td>
      <td className="px-4 py-3 whitespace-nowrap">
        <RiskBadge level={alert.riskLevel} variant="compact" />
      </td>
      <td className="px-4 py-3 whitespace-nowrap">
        <span className="inline-flex items-center gap-1.5">
          <span className={`h-2 w-2 rounded-full ${statusDotColors[alert.status] ?? 'bg-text-muted'}`} />
          <span className={`text-xs font-medium ${statusTextColors[alert.status] ?? 'text-text-muted'}`}>
            {statusLabel}
          </span>
        </span>
      </td>
      <td className="px-4 py-3 whitespace-nowrap">
        <div className="flex items-center gap-2">
          <div className="h-1.5 w-8 rounded-full bg-bg-elevated overflow-hidden">
            <div
              className={`h-full rounded-full ${scoreBarColors[alert.riskLevel] ?? 'bg-accent'}`}
              style={{ width: `${scorePercent}%` }}
            />
          </div>
          <span className="text-sm font-mono text-text-secondary">
            {alert.riskScore.toFixed(1)}
          </span>
        </div>
      </td>
    </tr>
  )
}
