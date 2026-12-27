import { api } from '@/api/client'
import type { FraudDashboardData, FraudRiskAssessment } from '@/types/fraud'

export async function fetchLatestFraudAssessment(claimId: string) {
  const response = await api.get<FraudRiskAssessment | ''>(`/api/v1/claims/${claimId}/fraud-assessment`)
  if (response.status === 204 || !response.data) {
    return null
  }
  return response.data
}

export async function runFraudAssessment(claimId: string) {
  const { data } = await api.post<FraudRiskAssessment>(`/api/v1/claims/${claimId}/fraud-assessment`)
  return data
}

export async function fetchFraudHistory(claimId: string) {
  const { data } = await api.get<FraudRiskAssessment[]>(`/api/v1/claims/${claimId}/fraud-assessment/history`)
  return data
}

export async function fetchFraudDashboard() {
  const { data } = await api.get<FraudDashboardData>('/api/v1/fraud/dashboard')
  return data
}
