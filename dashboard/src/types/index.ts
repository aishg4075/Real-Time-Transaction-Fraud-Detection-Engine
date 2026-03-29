export interface User {
  id: string
  username: string
  email: string
  displayName: string
  role: 'ANALYST' | 'ADMIN'
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  username: string
  role: string
  displayName: string
}

export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type AlertStatus = 'OPEN' | 'INVESTIGATING' | 'CONFIRMED_FRAUD' | 'FALSE_POSITIVE' | 'DISMISSED'

export interface AlertSummary {
  id: string
  transactionId: string
  riskLevel: RiskLevel
  riskScore: number
  status: AlertStatus
  amount: number
  merchantName: string
  createdAt: string
  assignedTo?: string
}

export interface AlertDetail extends AlertSummary {
  mlScore: number
  ruleFlags: string[]
  featureSummary: Record<string, number>
  contextSummary: string
  transaction: TransactionInfo
  priorityRank: number
  reviewedAt?: string
  reviewedBy?: string
}

export interface TransactionInfo {
  transactionId: string
  userRef: string
  merchantId: string
  merchantName: string
  amount: number
  currency: string
  country: string
  city: string
  channel: string
  cardType: string
  isInternational: boolean
  timestamp: string
}

export interface DashboardStats {
  totalTransactionsToday: number
  activeAlerts: number
  fraudRate: number
  avgResponseTimeMs: number
  criticalAlerts: number
  highAlerts: number
  confirmedFraud: number
  falsePositives: number
}

export interface RiskDistribution {
  riskLevel: RiskLevel
  count: number
}

export interface ThroughputPoint {
  hour: string
  transactions: number
  alerts: number
}

export interface PagedResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  page: number
  size: number
}
