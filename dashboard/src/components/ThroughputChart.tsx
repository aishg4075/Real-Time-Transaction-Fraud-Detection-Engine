import { AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts'
import type { ThroughputPoint } from '../types'

interface ThroughputChartProps {
  data: ThroughputPoint[]
}

function formatHour(iso: string): string {
  try {
    const d = new Date(iso)
    if (isNaN(d.getTime())) return iso
    return d.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit', hour12: false })
  } catch {
    return iso
  }
}

interface TooltipEntry {
  dataKey: string
  name: string
  value?: number
  color: string
}

function CustomTooltip({ active, payload, label }: { active?: boolean; payload?: TooltipEntry[]; label?: string }) {
  if (!active || !payload?.length) return null
  const formattedLabel = formatHour(label ?? '')
  return (
    <div className="bg-bg-elevated rounded-lg shadow-xl px-4 py-3" style={{ border: 'none' }}>
      <p className="text-text-secondary text-xs mb-2 font-mono">{formattedLabel}</p>
      {payload.map((entry: TooltipEntry) => (
        <div key={entry.dataKey} className="flex items-center gap-2 py-0.5">
          <span
            className="h-2 w-2 rounded-full shrink-0"
            style={{ backgroundColor: entry.color }}
          />
          <span className="text-text-muted text-xs">{entry.name}:</span>
          <span className="text-text-primary text-xs font-mono font-medium">
            {entry.value?.toLocaleString()}
          </span>
        </div>
      ))}
    </div>
  )
}

export default function ThroughputChart({ data }: ThroughputChartProps) {
  return (
    <div className="bg-bg-secondary/50 border border-border-subtle rounded-lg p-6">
      <h3 className="text-sm font-semibold text-text-secondary uppercase tracking-wider mb-4">
        Transaction Throughput (24h)
      </h3>
      <div className="h-80">
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={data} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
            <defs>
              <linearGradient id="txGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.4} />
                <stop offset="95%" stopColor="#3b82f6" stopOpacity={0} />
              </linearGradient>
              <linearGradient id="alertGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#ef4444" stopOpacity={0.3} />
                <stop offset="95%" stopColor="#ef4444" stopOpacity={0} />
              </linearGradient>
            </defs>
            <CartesianGrid stroke="rgba(255,255,255,0.03)" />
            <XAxis
              dataKey="hour"
              stroke="#64748b"
              tickFormatter={formatHour}
              tick={{ fill: '#64748b', fontSize: 11, fontFamily: "'JetBrains Mono', monospace" }}
            />
            <YAxis
              stroke="#64748b"
              tick={{ fill: '#64748b', fontSize: 11, fontFamily: "'JetBrains Mono', monospace" }}
            />
            <Tooltip content={<CustomTooltip />} />
            <Area
              type="monotone"
              dataKey="transactions"
              stroke="#3b82f6"
              fillOpacity={1}
              fill="url(#txGradient)"
              strokeWidth={2}
              name="Transactions"
            />
            <Area
              type="monotone"
              dataKey="alerts"
              stroke="#ef4444"
              fillOpacity={1}
              fill="url(#alertGradient)"
              strokeWidth={2}
              name="Alerts"
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>
    </div>
  )
}
