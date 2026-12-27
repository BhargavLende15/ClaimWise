import type { PolicyDetail, PolicyType, UserSummary } from '@/types/policy'

export type ClaimStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'DOCUMENT_PROCESSING'
  | 'UNDER_REVIEW'
  | 'ADDITIONAL_INFORMATION_REQUIRED'
  | 'INVESTIGATION_REQUIRED'
  | 'APPROVED'
  | 'REJECTED'
  | 'SETTLED'

export interface ClaimSummary {
  id: string
  claimNumber: string
  policyId: string
  policyNumber: string
  policyType: PolicyType
  title: string
  status: ClaimStatus
  claimedAmount: number
  incidentDate: string
  customer: UserSummary
  assignedOfficer: UserSummary | null
  assignedInvestigator: UserSummary | null
  submittedAt: string | null
  createdAt: string
  updatedAt: string
}

export interface ClaimDetail {
  id: string
  claimNumber: string
  status: ClaimStatus
  title: string
  description: string
  incidentDate: string
  incidentLocation: string
  claimedAmount: number
  policy: PolicyDetail
  customer: UserSummary
  assignedOfficer: UserSummary | null
  assignedInvestigator: UserSummary | null
  allowedNextStatuses: ClaimStatus[]
  submittedAt: string | null
  createdAt: string
  updatedAt: string
}

export interface ClaimStatusHistoryEntry {
  id: string
  fromStatus: ClaimStatus | null
  toStatus: ClaimStatus
  changedBy: UserSummary
  note: string | null
  changedAt: string
}

export interface ClaimStats {
  totalClaims: number
  openClaims: number
  actionRequiredClaims: number
  resolvedClaims: number
  assignedToMe: number
  unassignedClaims: number
  activePolicies: number
}

export interface CreateClaimPayload {
  policyId: string
  title: string
  description: string
  incidentDate: string
  incidentLocation: string
  claimedAmount: number
  submitImmediately: boolean
}

export interface UpdateClaimPayload {
  title: string
  description: string
  incidentDate: string
  incidentLocation: string
  claimedAmount: number
}
