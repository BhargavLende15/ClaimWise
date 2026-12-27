import type { ClaimStatus } from '@/types/claim'
import type { PolicyStatus, PolicyType } from '@/types/policy'

const currencyFormatter = new Intl.NumberFormat('en-US', {
  style: 'currency',
  currency: 'USD',
  maximumFractionDigits: 2,
})

const dateFormatter = new Intl.DateTimeFormat('en-US', {
  year: 'numeric',
  month: 'short',
  day: 'numeric',
})

const dateTimeFormatter = new Intl.DateTimeFormat('en-US', {
  year: 'numeric',
  month: 'short',
  day: 'numeric',
  hour: 'numeric',
  minute: '2-digit',
})

export function formatCurrency(value: number) {
  return currencyFormatter.format(value)
}

export function formatDate(value: string) {
  const parts = value.split('-').map(Number)
  if (parts.length === 3 && parts.every((n) => Number.isFinite(n))) {
    return dateFormatter.format(new Date(parts[0], parts[1] - 1, parts[2]))
  }
  return dateFormatter.format(new Date(value))
}

export function formatDateTime(value: string) {
  return dateTimeFormatter.format(new Date(value))
}

export function claimStatusLabel(status: ClaimStatus) {
  switch (status) {
    case 'DRAFT':
      return 'Draft'
    case 'SUBMITTED':
      return 'Submitted'
    case 'DOCUMENT_PROCESSING':
      return 'Document processing'
    case 'UNDER_REVIEW':
      return 'Under review'
    case 'ADDITIONAL_INFORMATION_REQUIRED':
      return 'Info required'
    case 'INVESTIGATION_REQUIRED':
      return 'Investigation'
    case 'APPROVED':
      return 'Approved'
    case 'REJECTED':
      return 'Rejected'
    case 'SETTLED':
      return 'Settled'
  }
}

export function policyStatusLabel(status: PolicyStatus) {
  switch (status) {
    case 'ACTIVE':
      return 'Active'
    case 'EXPIRED':
      return 'Expired'
    case 'CANCELLED':
      return 'Cancelled'
    case 'SUSPENDED':
      return 'Suspended'
  }
}

export function policyTypeLabel(type: PolicyType) {
  switch (type) {
    case 'AUTO':
      return 'Auto'
    case 'HEALTH':
      return 'Health'
    case 'HOME':
      return 'Home'
    case 'TRAVEL':
      return 'Travel'
    case 'LIFE':
      return 'Life'
  }
}

export const ALL_CLAIM_STATUSES: ClaimStatus[] = [
  'DRAFT',
  'SUBMITTED',
  'DOCUMENT_PROCESSING',
  'UNDER_REVIEW',
  'ADDITIONAL_INFORMATION_REQUIRED',
  'INVESTIGATION_REQUIRED',
  'APPROVED',
  'REJECTED',
  'SETTLED',
]

export const ALL_POLICY_TYPES: PolicyType[] = ['AUTO', 'HEALTH', 'HOME', 'TRAVEL', 'LIFE']

export const ALL_POLICY_STATUSES: PolicyStatus[] = ['ACTIVE', 'EXPIRED', 'CANCELLED', 'SUSPENDED']
