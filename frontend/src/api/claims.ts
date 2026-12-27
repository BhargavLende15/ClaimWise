import { api } from '@/api/client'
import type { PageResponse } from '@/types/auth'
import type {
  ClaimDetail,
  ClaimStats,
  ClaimStatus,
  ClaimStatusHistoryEntry,
  ClaimSummary,
  CreateClaimPayload,
  UpdateClaimPayload,
} from '@/types/claim'
import type { PolicyType } from '@/types/policy'

export interface ClaimListParams {
  status?: ClaimStatus | ''
  policyType?: PolicyType | ''
  scope?: 'all' | 'assigned' | 'unassigned'
  search?: string
  page?: number
  size?: number
}

export async function fetchClaimStats() {
  const { data } = await api.get<ClaimStats>('/api/v1/claims/stats')
  return data
}

export async function fetchClaims(params: ClaimListParams = {}) {
  const { data } = await api.get<PageResponse<ClaimSummary>>('/api/v1/claims', {
    params: {
      status: params.status || undefined,
      policyType: params.policyType || undefined,
      scope: params.scope && params.scope !== 'all' ? params.scope : undefined,
      search: params.search?.trim() || undefined,
      page: params.page ?? 0,
      size: params.size ?? 15,
    },
  })
  return data
}

export async function fetchClaim(id: string) {
  const { data } = await api.get<ClaimDetail>(`/api/v1/claims/${id}`)
  return data
}

export async function fetchClaimHistory(id: string) {
  const { data } = await api.get<ClaimStatusHistoryEntry[]>(`/api/v1/claims/${id}/history`)
  return data
}

export async function createClaim(payload: CreateClaimPayload) {
  const { data } = await api.post<ClaimDetail>('/api/v1/claims', payload)
  return data
}

export async function updateClaimDraft(id: string, payload: UpdateClaimPayload) {
  const { data } = await api.put<ClaimDetail>(`/api/v1/claims/${id}`, payload)
  return data
}

export async function submitClaim(id: string, note?: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${id}/submit`, note ? { note } : {})
  return data
}

export async function transitionClaimStatus(id: string, targetStatus: ClaimStatus, note?: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${id}/transition`, {
    targetStatus,
    note: note?.trim() || undefined,
  })
  return data
}

export async function assignClaimOfficer(id: string, officerId: string, note?: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${id}/assign`, {
    officerId,
    note: note?.trim() || undefined,
  })
  return data
}

export async function assignClaimInvestigator(id: string, investigatorId: string, note?: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${id}/assign-investigator`, {
    investigatorId,
    note: note?.trim() || undefined,
  })
  return data
}
