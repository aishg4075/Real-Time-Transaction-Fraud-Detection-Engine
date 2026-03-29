import { render, screen, waitFor } from '@testing-library/react'
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { BrowserRouter } from 'react-router-dom'
import { AuthContext } from '../context/authContextValue'
import type { AuthContextType } from '../context/authContextValue'
import Dashboard from '../pages/Dashboard'
import type { DashboardStats, RiskDistribution, ThroughputPoint, AlertSummary } from '../types'

// Mock the dashboard API module
vi.mock('../api/dashboard', () => ({
  getStats: vi.fn(),
  getRiskDistribution: vi.fn(),
  getThroughput: vi.fn(),
  getRecentAlerts: vi.fn(),
}))

// Mock the SSE hook so LiveAlertFeed does not open a real EventSource
vi.mock('../hooks/useSse', () => ({
  useSse: () => ({ alerts: [], connected: false }),
}))

// Mock recharts ResponsiveContainer to avoid layout measurement issues in jsdom
vi.mock('recharts', async () => {
  const original = await vi.importActual<typeof import('recharts')>('recharts')
  return {
    ...original,
    ResponsiveContainer: ({ children }: { children: React.ReactNode }) => (
      <div style={{ width: 500, height: 300 }}>{children}</div>
    ),
  }
})

const mockStats: DashboardStats = {
  totalTransactionsToday: 12500,
  activeAlerts: 37,
  fraudRate: 1.24,
  avgResponseTimeMs: 45,
  criticalAlerts: 5,
  highAlerts: 12,
  confirmedFraud: 8,
  falsePositives: 3,
}

const mockRiskDist: RiskDistribution[] = [
  { riskLevel: 'CRITICAL', count: 5 },
  { riskLevel: 'HIGH', count: 12 },
  { riskLevel: 'MEDIUM', count: 20 },
  { riskLevel: 'LOW', count: 80 },
]

const mockThroughput: ThroughputPoint[] = [
  { hour: '00:00', transactions: 100, alerts: 2 },
  { hour: '01:00', transactions: 80, alerts: 1 },
]

const mockAlerts: AlertSummary[] = [
  {
    id: 'alert-1',
    transactionId: 'tx-abc123def456gh',
    riskLevel: 'CRITICAL',
    riskScore: 95,
    status: 'OPEN',
    amount: 5000.0,
    merchantName: 'Suspicious Corp',
    createdAt: '2026-03-26T10:30:00Z',
  },
]

const authValue: AuthContextType = {
  user: { username: 'analyst1', role: 'ANALYST', displayName: 'Test Analyst' },
  token: 'fake-token',
  login: vi.fn(),
  logout: vi.fn(),
  isAuthenticated: true,
  isAdmin: false,
}

function renderDashboard() {
  return render(
    <AuthContext.Provider value={authValue}>
      <BrowserRouter>
        <Dashboard />
      </BrowserRouter>
    </AuthContext.Provider>
  )
}

describe('Dashboard', () => {
  beforeEach(async () => {
    vi.clearAllMocks()
    const dashboardApi = await import('../api/dashboard')
    vi.mocked(dashboardApi.getStats).mockResolvedValue(mockStats)
    vi.mocked(dashboardApi.getRiskDistribution).mockResolvedValue(mockRiskDist)
    vi.mocked(dashboardApi.getThroughput).mockResolvedValue(mockThroughput)
    vi.mocked(dashboardApi.getRecentAlerts).mockResolvedValue(mockAlerts)
  })

  it('renders dashboard heading after data loads', async () => {
    renderDashboard()

    await waitFor(() => {
      expect(screen.getByText('Dashboard')).toBeInTheDocument()
    })
    expect(screen.getByText('Real-time fraud detection overview')).toBeInTheDocument()
  })

  it('renders stats cards with fetched data', async () => {
    renderDashboard()

    await waitFor(() => {
      expect(screen.getByText('Total Transactions')).toBeInTheDocument()
    })
    expect(screen.getByText('Active Alerts')).toBeInTheDocument()
    expect(screen.getByText('Fraud Rate')).toBeInTheDocument()
    expect(screen.getByText('Critical Alerts')).toBeInTheDocument()

    // Check that the stat values are rendered
    expect(screen.getByText('12,500')).toBeInTheDocument()
    expect(screen.getByText('37')).toBeInTheDocument()
    expect(screen.getByText('1.24%')).toBeInTheDocument()
    expect(screen.getByText('5')).toBeInTheDocument()
  })

  it('shows skeleton loading state before data is fetched', () => {
    renderDashboard()

    // Skeleton loading divs should be present
    const skeletons = document.querySelectorAll('.skeleton')
    expect(skeletons.length).toBeGreaterThan(0)
  })
})
