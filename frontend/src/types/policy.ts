export type PolicyType = 'AUTO' | 'HEALTH' | 'HOME' | 'TRAVEL' | 'LIFE'

export type PolicyStatus = 'ACTIVE' | 'EXPIRED' | 'CANCELLED' | 'SUSPENDED'

export interface UserSummary {
  id: string
  firstName: string
  lastName: string
  email: string
  role: 'CUSTOMER' | 'CLAIM_OFFICER' | 'INVESTIGATOR' | 'ADMIN'
}

export interface PolicySummary {
  id: string
  policyNumber: string
  policyType: PolicyType
  status: PolicyStatus
  planName: string
  coverageAmount: number
  deductible: number
  maxClaimLimit: number
  effectiveFrom: string
  effectiveUntil: string
  customer: UserSummary
}

export interface PolicyDetail extends PolicySummary {
  description: string
  coverages: string[]
  exclusions: string[]
  createdAt: string
  updatedAt: string
}

export interface CreatePolicyPayload {
  customerId: string
  policyType: PolicyType
  planName: string
  description: string
  coverageAmount: number
  deductible: number
  maxClaimLimit: number
  effectiveFrom: string
  effectiveUntil: string
  coverages: string[]
  exclusions: string[]
}
