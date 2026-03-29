import type { RiskLevel } from '../types'

const dotColorMap: Record<RiskLevel, string> = {
  CRITICAL: 'bg-critical',
  HIGH: 'bg-high',
  MEDIUM: 'bg-medium',
  LOW: 'bg-low',
}

const textColorMap: Record<RiskLevel, string> = {
  CRITICAL: 'text-critical',
  HIGH: 'text-high',
  MEDIUM: 'text-medium',
  LOW: 'text-low',
}

const pillColorMap: Record<RiskLevel, string> = {
  CRITICAL: 'bg-critical-bg text-critical border-critical-border',
  HIGH: 'bg-high-bg text-high border-high-border',
  MEDIUM: 'bg-medium-bg text-medium border-medium-border',
  LOW: 'bg-low-bg text-low border-low-border',
}

interface RiskBadgeProps {
  level: RiskLevel
  variant?: 'compact' | 'pill'
}

export default function RiskBadge({ level, variant = 'compact' }: RiskBadgeProps) {
  if (variant === 'pill') {
    return (
      <span
        className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${pillColorMap[level]}`}
      >
        {level}
      </span>
    )
  }

  return (
    <span className="inline-flex items-center gap-1.5">
      <span className={`w-1.5 h-1.5 rounded-full ${dotColorMap[level]}`} />
      <span className={`text-[0.7rem] uppercase font-semibold tracking-wider ${textColorMap[level]}`}>
        {level}
      </span>
    </span>
  )
}
