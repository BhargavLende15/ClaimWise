import { api } from '@/api/client'
import type { AiInvestigationReport, AiStatus } from '@/types/ai'

export async function fetchAiStatus() {
  const { data } = await api.get<AiStatus>('/api/v1/ai/status')
  return data
}

export async function fetchLatestAiReport(claimId: string) {
  const response = await api.get<AiInvestigationReport | ''>(`/api/v1/claims/${claimId}/ai-investigation`)
  if (response.status === 204 || !response.data) {
    return null
  }
  return response.data
}

export async function generateAiReport(claimId: string) {
  const { data } = await api.post<AiInvestigationReport>(`/api/v1/claims/${claimId}/ai-investigation`)
  return data
}

export async function fetchAiReportHistory(claimId: string) {
  const { data } = await api.get<AiInvestigationReport[]>(`/api/v1/claims/${claimId}/ai-investigation/history`)
  return data
}
