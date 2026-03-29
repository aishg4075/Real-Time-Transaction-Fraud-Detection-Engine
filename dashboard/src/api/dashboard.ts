import apiClient from './client'
import type { DashboardStats, RiskDistribution, ThroughputPoint, AlertSummary } from '../types'

export async function getStats(): Promise<DashboardStats> {
  const response = await apiClient.get<DashboardStats>('/dashboard/stats')
  return response.data
}

export async function getRiskDistribution(): Promise<RiskDistribution[]> {
  const response = await apiClient.get<RiskDistribution[]>('/dashboard/risk-distribution')
  return response.data
}

export async function getThroughput(): Promise<ThroughputPoint[]> {
  const response = await apiClient.get<ThroughputPoint[]>('/dashboard/throughput')
  return response.data
}

export async function getRecentAlerts(): Promise<AlertSummary[]> {
  const response = await apiClient.get<AlertSummary[]>('/dashboard/recent-alerts')
  return response.data
}
