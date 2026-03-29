import { PieChart, Pie, Cell, ResponsiveContainer, Tooltip } from 'recharts'
import type { RiskDistribution } from '../types'

const COLORS: Record<string, string> = {
  CRITICAL: '#ef4444',
  HIGH: '#f97316',
  MEDIUM: '#eab308',
  LOW: '#22c55e',
}

interface RiskDistributionChartProps {
  data: RiskDistribution[]
}

function CustomTooltip({ active, payload }: { active?: boolean; payload?: Array<{ payload: RiskDistribution }> }) {
  if (!active || !payload?.[0]) return null
  const { riskLevel, count } = payload[0].payload as RiskDistribution
  return (
    <div
      style={{
        backgroundColor: '#1a2332',
        border: 'none',
        borderRadius: '0.5rem',
        padding: '8px 12px',
        boxShadow: '0 10px 25px rgba(0,0,0,0.4)',
      }}
    >
      <p style={{ color: COLORS[riskLevel] ?? '#64748b', fontSize: 12, margin: 0, fontWeight: 600 }}>
        {riskLevel}
      </p>
      <p style={{ color: '#e2e8f0', fontSize: 13, margin: 0, fontFamily: "'JetBrains Mono', monospace" }}>
        {count} alerts
      </p>
    </div>
  )
}

function CenterLabel({ viewBox, total }: { viewBox?: { cx: number; cy: number }; total: number }) {
  if (!viewBox) return null
  const { cx, cy } = viewBox
  return (
    <text
      x={cx}
      y={cy}
      textAnchor="middle"
      dominantBaseline="central"
    >
      <tspan
        x={cx}
        dy="-0.3em"
        style={{
          fontSize: 28,
          fontWeight: 700,
          fill: '#e2e8f0',
          fontFamily: "'JetBrains Mono', monospace",
        }}
      >
        {total}
      </tspan>
      <tspan
        x={cx}
        dy="1.6em"
        style={{
          fontSize: 11,
          fill: '#64748b',
          fontFamily: "'Inter', sans-serif",
          textTransform: 'uppercase' as const,
          letterSpacing: '0.05em',
        }}
      >
        Total
      </tspan>
    </text>
  )
}

export default function RiskDistributionChart({ data }: RiskDistributionChartProps) {
  const total = data.reduce((sum, d) => sum + d.count, 0)
  const isEmpty = total === 0

  return (
    <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
      <h3 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">
        Risk Distribution
      </h3>

      {isEmpty ? (
        <div className="flex items-center justify-center h-72">
          <p className="text-text-muted text-sm">No alerts recorded</p>
        </div>
      ) : (
        <>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={data}
                  cx="50%"
                  cy="50%"
                  innerRadius={70}
                  outerRadius={110}
                  dataKey="count"
                  nameKey="riskLevel"
                  stroke="none"
                  label={false}
                >
                  {data.map((entry) => (
                    <Cell key={entry.riskLevel} fill={COLORS[entry.riskLevel] ?? '#64748b'} />
                  ))}
                </Pie>
                <Pie
                  data={[{ value: 1 }]}
                  cx="50%"
                  cy="50%"
                  innerRadius={0}
                  outerRadius={0}
                  dataKey="value"
                  isAnimationActive={false}
                >
                  <CenterLabel total={total} />
                </Pie>
                <Tooltip content={<CustomTooltip />} />
              </PieChart>
            </ResponsiveContainer>
          </div>

          <div className="flex flex-wrap items-center justify-center gap-x-5 gap-y-2 mt-4">
            {data.map((entry) => {
              const pct = total > 0 ? ((entry.count / total) * 100).toFixed(1) : '0.0'
              return (
                <div key={entry.riskLevel} className="flex items-center gap-2 text-xs">
                  <span
                    className="h-2.5 w-2.5 rounded-full shrink-0"
                    style={{ backgroundColor: COLORS[entry.riskLevel] ?? '#64748b' }}
                  />
                  <span className="text-text-secondary font-medium">{entry.riskLevel}:</span>
                  <span className="text-text-primary font-mono">
                    {entry.count} ({pct}%)
                  </span>
                </div>
              )
            })}
          </div>
        </>
      )}
    </div>
  )
}
