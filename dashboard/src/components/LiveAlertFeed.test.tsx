import { render, screen } from '@testing-library/react'
import { describe, it, expect, vi } from 'vitest'
import LiveAlertFeed from '../components/LiveAlertFeed'
import type { AlertSummary } from '../types'

// Mock the SSE hook to avoid opening real EventSource connections
vi.mock('../hooks/useSse', () => ({
  useSse: () => ({ alerts: [], connected: false }),
}))

const sampleAlerts: AlertSummary[] = [
  {
    id: 'alert-001',
    transactionId: 'tx-abcdef1234567890',
    riskLevel: 'CRITICAL',
    riskScore: 98,
    status: 'OPEN',
    amount: 15250.75,
    merchantName: 'Offshore Trading Ltd',
    createdAt: '2026-03-26T14:22:00Z',
  },
  {
    id: 'alert-002',
    transactionId: 'tx-ghijkl9876543210',
    riskLevel: 'HIGH',
    riskScore: 82,
    status: 'INVESTIGATING',
    amount: 3400.0,
    merchantName: 'QuickCash ATM',
    createdAt: '2026-03-26T14:18:00Z',
  },
]

describe('LiveAlertFeed', () => {
  it('renders "Live Alert Feed" heading', () => {
    render(<LiveAlertFeed />)

    expect(screen.getByText('Live Alert Feed')).toBeInTheDocument()
  })

  it('renders alert items when fallbackAlerts are provided', () => {
    render(<LiveAlertFeed fallbackAlerts={sampleAlerts} />)

    // Merchant names should appear
    expect(screen.getByText('Offshore Trading Ltd')).toBeInTheDocument()
    expect(screen.getByText('QuickCash ATM')).toBeInTheDocument()

    // Amounts should be formatted and rendered
    expect(screen.getByText('$15,250.75')).toBeInTheDocument()
    expect(screen.getByText('$3,400.00')).toBeInTheDocument()

    // Risk level badges should be visible
    expect(screen.getByText('CRITICAL')).toBeInTheDocument()
    expect(screen.getByText('HIGH')).toBeInTheDocument()
  })
})
