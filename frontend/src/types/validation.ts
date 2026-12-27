import type { UserSummary } from '@/types/policy'

export type ValidationOverallStatus = 'ELIGIBLE' | 'REVIEW_REQUIRED' | 'INELIGIBLE'

export type ValidationCheckStatus = 'PASSED' | 'WARNING' | 'FAILED'

export interface PolicyValidationCheck {
  id: string
  ruleCode: string
  label: string
  status: ValidationCheckStatus
  message: string
}

export interface PolicyValidationResult {
  id: string
  claimId: string
  policyId: string
  policyNumber: string
  overallStatus: ValidationOverallStatus
  claimedAmount: number
  deductibleApplied: number
  maxClaimLimit: number
  coverageAmount: number
  eligibleAmount: number
  summary: string
  evaluatedBy: UserSummary
  evaluatedAt: string
  checks: PolicyValidationCheck[]
}
