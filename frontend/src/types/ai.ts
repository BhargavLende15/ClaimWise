import type { UserSummary } from '@/types/policy'

export type AiReportStatus = 'COMPLETED' | 'UNAVAILABLE' | 'FAILED'

export interface AiStatus {
  enabled: boolean
  available: boolean
  provider: string
  chatModel: string
  embeddingModel: string
  baseUrl: string
  message: string
}

export interface SimilarClaimItem {
  claimId: string
  claimNumber: string
  title: string
  policyType: string
  status: string
  claimedAmount: number
  similarityScore: number
  similarityMethod: 'PGVECTOR_COSINE' | 'POLICY_TYPE_FALLBACK' | string
}

export interface AiInvestigationReport {
  id: string
  claimId: string
  claimNumber: string
  status: AiReportStatus
  provider: string
  modelName: string
  embeddingModel: string | null
  usedRag: boolean
  summary: string | null
  extractedInformation: Record<string, string>
  inconsistencies: string[]
  missingInformation: string[]
  investigationSteps: string[]
  evidenceReferences: string[]
  similarClaims: SimilarClaimItem[]
  uncertainties: string[]
  disclaimer: string
  errorMessage: string | null
  requestedBy: UserSummary
  generatedAt: string
}
