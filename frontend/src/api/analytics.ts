import { api } from '@/api/client'
import type { AnalyticsOverview, CustomerAnalytics } from '@/types/analytics'

export async function fetchAnalyticsOverview() {
  const { data } = await api.get<AnalyticsOverview>('/api/v1/analytics/overview')
  return data
}

export async function fetchCustomerAnalytics() {
  const { data } = await api.get<CustomerAnalytics>('/api/v1/analytics/customer-summary')
  return data
}
