import apiClient from './client'
import type { LoginResponse } from '../types'

export async function login(username: string, password: string): Promise<LoginResponse> {
  const response = await apiClient.post<LoginResponse>('/auth/login', { username, password })
  return response.data
}

export async function getMe(): Promise<LoginResponse> {
  const response = await apiClient.get<LoginResponse>('/auth/me')
  return response.data
}
