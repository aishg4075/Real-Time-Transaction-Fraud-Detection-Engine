import apiClient from './client'
import type { AlertSummary, AlertDetail, PagedResponse, RiskLevel, AlertStatus } from '../types'

interface AlertParams {
  status?: AlertStatus
  riskLevel?: RiskLevel
  page?: number
  size?: number
}

export async function getAlerts(params: AlertParams = {}): Promise<PagedResponse<AlertSummary>> {
  const response = await apiClient.get<PagedResponse<AlertSummary>>('/alerts', { params })
  return response.data
}

export async function getAlertDetail(id: string): Promise<AlertDetail> {
  const response = await apiClient.get<AlertDetail>(`/alerts/${id}`)
  return response.data
}

export async function updateAlertStatus(id: string, status: AlertStatus): Promise<void> {
  await apiClient.put(`/alerts/${id}/status`, { status })
}

export async function assignAlert(id: string, assignedTo: string): Promise<void> {
  await apiClient.put(`/alerts/${id}/assign`, { assignedTo })
}

interface AlertStatsResponse {
  totalOpen: number
  totalInvestigating: number
  totalConfirmedFraud: number
  totalFalsePositive: number
  totalDismissed: number
}

export async function getAlertStats(): Promise<AlertStatsResponse> {
  const response = await apiClient.get<AlertStatsResponse>('/alerts/stats')
  return response.data
}
