import type { AlertSummary } from '../types'
import RiskBadge from './RiskBadge'

interface TransactionTimelineProps {
  transactions: AlertSummary[]
}

export default function TransactionTimeline({ transactions }: TransactionTimelineProps) {
  const items = transactions.slice(0, 5)

  if (items.length === 0) {
    return (
      <div className="bg-slate-800 border border-slate-700 rounded-xl p-6">
        <h3 className="text-lg font-semibold text-slate-100 mb-4">Recent Transactions</h3>
        <p className="text-slate-500 text-sm text-center py-4">No transactions available</p>
      </div>
    )
  }

  return (
    <div className="bg-slate-800 border border-slate-700 rounded-xl p-6">
      <h3 className="text-lg font-semibold text-slate-100 mb-4">Recent Transactions</h3>
      <div className="relative">
        {/* Timeline line */}
        <div className="absolute left-4 top-0 bottom-0 w-px bg-slate-700" />

        <div className="space-y-4">
          {items.map((tx, index) => (
            <div key={tx.id} className="relative flex items-start gap-4 pl-10">
              {/* Dot on timeline */}
              <div
                className={`absolute left-2.5 top-1.5 h-3 w-3 rounded-full border-2 border-slate-800 ${
                  index === 0 ? 'bg-blue-400' : 'bg-slate-600'
                }`}
              />

              <div className="flex-1 flex items-center justify-between bg-slate-900/50 rounded-lg p-3 border border-slate-700/50">
                <div>
                  <p className="text-sm font-mono text-slate-200">
                    {tx.transactionId.slice(0, 16)}...
                  </p>
                  <p className="text-xs text-slate-500 mt-0.5">
                    {new Date(tx.createdAt).toLocaleString()}
                  </p>
                </div>
                <div className="flex items-center gap-3">
                  <span className="text-sm font-semibold text-slate-200">
                    ${tx.amount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                  </span>
                  <RiskBadge level={tx.riskLevel} />
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}
