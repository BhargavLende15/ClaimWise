import { api } from '@/api/client'
import type { UserSummary } from '@/types/policy'

export async function fetchOfficers() {
  const { data } = await api.get<UserSummary[]>('/api/v1/staff/officers')
  return data
}

export async function fetchInvestigators() {
  const { data } = await api.get<UserSummary[]>('/api/v1/staff/investigators')
  return data
}

export async function fetchCustomers() {
  const { data } = await api.get<UserSummary[]>('/api/v1/staff/customers')
  return data
}
