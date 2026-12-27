import { api } from '@/api/client'
import type { PageResponse } from '@/types/auth'
import type { CreatePolicyPayload, PolicyDetail, PolicyStatus, PolicySummary, PolicyType } from '@/types/policy'

export interface PolicyListParams {
  policyType?: PolicyType | ''
  status?: PolicyStatus | ''
  search?: string
  page?: number
  size?: number
}

export async function fetchPolicies(params: PolicyListParams = {}) {
  const { data } = await api.get<PageResponse<PolicySummary>>('/api/v1/policies', {
    params: {
      policyType: params.policyType || undefined,
      status: params.status || undefined,
      search: params.search?.trim() || undefined,
      page: params.page ?? 0,
      size: params.size ?? 20,
    },
  })
  return data
}

export async function fetchPolicy(id: string) {
  const { data } = await api.get<PolicyDetail>(`/api/v1/policies/${id}`)
  return data
}

export async function createPolicy(payload: CreatePolicyPayload) {
  const { data } = await api.post<PolicyDetail>('/api/v1/policies', payload)
  return data
}

export async function updatePolicyStatus(id: string, status: PolicyStatus) {
  const { data } = await api.patch<PolicyDetail>(`/api/v1/policies/${id}/status`, { status })
  return data
}
