import { api } from '@/api/client'
import type { PolicyValidationResult } from '@/types/validation'

export async function fetchLatestValidation(claimId: string) {
  const response = await api.get<PolicyValidationResult | ''>(`/api/v1/claims/${claimId}/validation`)
  if (response.status === 204 || !response.data) {
    return null
  }
  return response.data
}

export async function runPolicyValidation(claimId: string) {
  const { data } = await api.post<PolicyValidationResult>(`/api/v1/claims/${claimId}/validation`)
  return data
}

export async function fetchValidationHistory(claimId: string) {
  const { data } = await api.get<PolicyValidationResult[]>(`/api/v1/claims/${claimId}/validation/history`)
  return data
}
