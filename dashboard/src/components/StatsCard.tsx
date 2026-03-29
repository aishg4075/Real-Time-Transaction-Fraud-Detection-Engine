interface StatsCardProps {
  title: string
  value: string | number
  icon?: string
  trend?: string
  trendUp?: boolean
  accentColor?: string
}

export default function StatsCard({ title, value, trend, trendUp, accentColor }: StatsCardProps) {
  const isCriticalPulse =
    accentColor === '#ef4444' && typeof value === 'number' && value > 0

  return (
    <div
      className={`border-l-[3px] bg-bg-secondary/50 px-5 py-4${isCriticalPulse ? ' animate-pulse-glow' : ''}`}
      style={{ borderLeftColor: accentColor || 'var(--color-accent)' }}
    >
      <p className="text-[0.7rem] uppercase tracking-[0.1em] font-medium text-text-muted mb-2">
        {title}
      </p>
      <p className="font-mono text-[2.25rem] font-bold text-text-primary leading-none">
        {value}
      </p>
      {trend && (
        <p
          className={`text-xs font-medium mt-1.5 ${
            trendUp ? 'text-low' : 'text-critical'
          }`}
        >
          {trend}
        </p>
      )}
    </div>
  )
}
