import type { RoleName } from '@/types/auth'
import type { UserSummary } from '@/types/policy'

export type NotificationType =
  | 'STATUS_CHANGED'
  | 'INFO_REQUESTED'
  | 'ASSIGNED'
  | 'DECISION_RECORDED'
  | 'DOCUMENT_UPLOADED'

export interface NotificationItem {
  id: string
  claimId: string | null
  type: NotificationType
  title: string
  message: string
  read: boolean
  readAt: string | null
  createdAt: string
}

export interface AuditEventItem {
  id: string
  entityType: string
  entityId: string
  claimId: string | null
  action: string
  actor: UserSummary
  actorRole: RoleName
  reason: string | null
  metadataJson: string | null
  occurredAt: string
}

export interface ClaimNoteItem {
  id: string
  claimId: string
  author: UserSummary
  content: string
  internalOnly: boolean
  createdAt: string
}

export interface MemberWorkload {
  userId: string
  name: string
  email: string
  role: RoleName
  activeCount: number
  totalAssignedCount: number
}

export interface StaffWorkload {
  unassignedClaims: number
  officers: MemberWorkload[]
  investigators: MemberWorkload[]
}
