import { render, screen } from '@testing-library/react'
import { describe, it, expect, vi } from 'vitest'
import { BrowserRouter } from 'react-router-dom'
import AlertTable from '../components/AlertTable'
import type { AlertSummary } from '../types'

const mockAlerts: AlertSummary[] = [
  {
    id: 'alert-001',
    transactionId: 'txn-abc123456789',
    riskLevel: 'CRITICAL',
    riskScore: 95.2,
    status: 'OPEN',
    amount: 5000.0,
    merchantName: 'Suspicious Store',
    createdAt: '2026-03-25T10:30:00Z',
  },
  {
    id: 'alert-002',
    transactionId: 'txn-def987654321',
    riskLevel: 'HIGH',
    riskScore: 82.7,
    status: 'INVESTIGATING',
    amount: 1250.5,
    merchantName: 'Another Merchant',
    createdAt: '2026-03-25T11:00:00Z',
  },
]

function renderAlertTable(alerts: AlertSummary[] = mockAlerts) {
  const onAlertClick = vi.fn()
  return render(
    <BrowserRouter>
      <AlertTable alerts={alerts} onAlertClick={onAlertClick} />
    </BrowserRouter>
  )
}

describe('AlertTable', () => {
  it('renders table headers', () => {
    renderAlertTable()
    expect(screen.getByText('Time')).toBeInTheDocument()
    expect(screen.getByText('Transaction ID')).toBeInTheDocument()
    expect(screen.getByText('Amount')).toBeInTheDocument()
    expect(screen.getByText('Risk Level')).toBeInTheDocument()
    expect(screen.getByText('Status')).toBeInTheDocument()
    expect(screen.getByText('Score')).toBeInTheDocument()
  })

  it('renders alert rows with data', () => {
    renderAlertTable()
    // Transaction IDs are sliced to first 12 chars + "..."
    expect(screen.getByText('txn-abc12345...')).toBeInTheDocument()
    expect(screen.getByText('txn-def98765...')).toBeInTheDocument()
    // Risk badges
    expect(screen.getByText('CRITICAL')).toBeInTheDocument()
    expect(screen.getByText('HIGH')).toBeInTheDocument()
    // Risk scores
    expect(screen.getByText('95.2')).toBeInTheDocument()
    expect(screen.getByText('82.7')).toBeInTheDocument()
    // Statuses (underscores replaced with spaces)
    expect(screen.getByText('OPEN')).toBeInTheDocument()
    expect(screen.getByText('INVESTIGATING')).toBeInTheDocument()
  })
})
