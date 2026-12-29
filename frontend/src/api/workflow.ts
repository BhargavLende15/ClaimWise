import { api } from '@/api/client'
import type { PageResponse } from '@/types/auth'
import type { ClaimDetail } from '@/types/claim'
import type { AuditEventItem, ClaimNoteItem, NotificationItem, StaffWorkload } from '@/types/workflow'

export async function requestClaimInfo(claimId: string, reason: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${claimId}/request-info`, { reason })
  return data
}

export async function escalateClaimInvestigation(claimId: string, reason: string, investigatorId?: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${claimId}/escalate-investigation`, {
    reason,
    investigatorId: investigatorId || undefined,
  })
  return data
}

export type InvestigationRecommendation = 'APPROVE' | 'REJECT' | 'REQUEST_INFO'

export async function completeInvestigation(
  claimId: string,
  findings: string,
  recommendation?: InvestigationRecommendation | '',
) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${claimId}/complete-investigation`, {
    findings,
    recommendation: recommendation || undefined,
  })
  return data
}

export async function approveClaim(claimId: string, reason: string, approvedAmount?: number) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${claimId}/approve`, {
    reason,
    approvedAmount: approvedAmount !== undefined && Number.isFinite(approvedAmount) ? approvedAmount : undefined,
  })
  return data
}

export async function rejectClaim(claimId: string, reason: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${claimId}/reject`, { reason })
  return data
}

export async function settleClaim(claimId: string, note?: string) {
  const { data } = await api.post<ClaimDetail>(`/api/v1/claims/${claimId}/settle`, note ? { note } : {})
  return data
}

export async function fetchClaimNotes(claimId: string) {
  const { data } = await api.get<ClaimNoteItem[]>(`/api/v1/claims/${claimId}/notes`)
  return data
}

export async function addClaimNote(claimId: string, content: string, internalOnly: boolean) {
  const { data } = await api.post<ClaimNoteItem>(`/api/v1/claims/${claimId}/notes`, { content, internalOnly })
  return data
}

export async function fetchClaimAuditEvents(claimId: string) {
  const { data } = await api.get<AuditEventItem[]>(`/api/v1/claims/${claimId}/audit-events`)
  return data
}

export async function fetchAuditEvents(params: { action?: string; entityType?: string; page?: number; size?: number } = {}) {
  const { data } = await api.get<PageResponse<AuditEventItem>>('/api/v1/audit-events', {
    params: {
      action: params.action || undefined,
      entityType: params.entityType || undefined,
      page: params.page ?? 0,
      size: params.size ?? 20,
    },
  })
  return data
}

export async function fetchStaffWorkload() {
  const { data } = await api.get<StaffWorkload>('/api/v1/claims/workload')
  return data
}

export async function fetchNotifications(unreadOnly = false, page = 0, size = 20) {
  const { data } = await api.get<PageResponse<NotificationItem>>('/api/v1/notifications', {
    params: { unreadOnly, page, size },
  })
  return data
}

export async function fetchUnreadNotificationCount() {
  const { data } = await api.get<{ unreadCount: number }>('/api/v1/notifications/unread-count')
  return data.unreadCount
}

export async function markNotificationRead(id: string) {
  const { data } = await api.post<NotificationItem>(`/api/v1/notifications/${id}/read`)
  return data
}

export async function markAllNotificationsRead() {
  const { data } = await api.post<{ updated: number }>('/api/v1/notifications/read-all')
  return data.updated
}
