import type { ClaimStatus } from '@/types/claim'
import type { RiskLevel } from '@/types/fraud'
import type { PolicyType } from '@/types/policy'

export interface StatusCount {
  status: ClaimStatus
  count: number
}

export interface PolicyTypeMetric {
  policyType: PolicyType
  count: number
  claimedAmount: number
}

export interface MonthlyTrend {
  month: string
  count: number
  claimedAmount: number
}

export interface RiskCount {
  riskLevel: RiskLevel
  count: number
}

export interface WorkloadMetric {
  name: string
  activeCount: number
  totalCount: number
}

export interface AnalyticsOverview {
  totalClaims: number
  openClaims: number
  approvedOrSettledClaims: number
  rejectedClaims: number
  unassignedClaims: number
  totalClaimedAmount: number
  totalPotentialPayout: number
  averageProcessingHours: number | null
  statusDistribution: StatusCount[]
  policyTypeDistribution: PolicyTypeMetric[]
  monthlyTrends: MonthlyTrend[]
  fraudRiskDistribution: RiskCount[]
  officerWorkload: WorkloadMetric[]
}

export interface CustomerAnalytics {
  totalClaims: number
  openClaims: number
  resolvedClaims: number
  totalClaimedAmount: number
  statusDistribution: StatusCount[]
  policyTypeDistribution: PolicyTypeMetric[]
}
