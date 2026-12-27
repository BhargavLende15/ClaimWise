import type { ClaimStatus } from '@/types/claim'
import type { PolicyType, UserSummary } from '@/types/policy'

export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH'

export interface FraudRiskIndicator {
  id: string
  indicatorCode: string
  title: string
  severity: RiskLevel
  scoreContribution: number
  explanation: string
  evidenceReference: string | null
}

export interface FraudRiskAssessment {
  id: string
  claimId: string
  claimNumber: string
  riskScore: number
  riskLevel: RiskLevel
  disclaimer: string
  summary: string
  evaluatedBy: UserSummary
  evaluatedAt: string
  indicators: FraudRiskIndicator[]
}

export interface FlaggedClaimItem {
  assessmentId: string
  claimId: string
  claimNumber: string
  title: string
  claimStatus: ClaimStatus
  policyType: PolicyType
  claimedAmount: number
  customerName: string
  riskScore: number
  riskLevel: RiskLevel
  indicatorCount: number
  summary: string
  evaluatedAt: string
}

export interface FraudDashboardData {
  totalAssessedClaims: number
  highRiskCount: number
  mediumRiskCount: number
  lowRiskCount: number
  disclaimer: string
  assessedClaims: FlaggedClaimItem[]
}
