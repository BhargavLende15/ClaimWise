import { cn } from '@/lib/utils'
import type { ClaimStatus } from '@/types/claim'
import type { PolicyStatus, PolicyType } from '@/types/policy'
import { claimStatusLabel, policyStatusLabel, policyTypeLabel } from '@/utils/format'

const claimStyles: Record<ClaimStatus, string> = {
  DRAFT: 'bg-slate-100 text-slate-700 border-slate-200',
  SUBMITTED: 'bg-blue-50 text-blue-700 border-blue-200',
  DOCUMENT_PROCESSING: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  UNDER_REVIEW: 'bg-amber-50 text-amber-800 border-amber-200',
  ADDITIONAL_INFORMATION_REQUIRED: 'bg-orange-50 text-orange-800 border-orange-200',
  INVESTIGATION_REQUIRED: 'bg-purple-50 text-purple-800 border-purple-200',
  APPROVED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  REJECTED: 'bg-red-50 text-red-700 border-red-200',
  SETTLED: 'bg-teal-50 text-teal-800 border-teal-200',
}

const policyStyles: Record<PolicyStatus, string> = {
  ACTIVE: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  EXPIRED: 'bg-slate-100 text-slate-700 border-slate-200',
  CANCELLED: 'bg-red-50 text-red-700 border-red-200',
  SUSPENDED: 'bg-amber-50 text-amber-800 border-amber-200',
}

export function ClaimStatusBadge({ status, className }: { status: ClaimStatus; className?: string }) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium whitespace-nowrap',
        claimStyles[status],
        className,
      )}
    >
      {claimStatusLabel(status)}
    </span>
  )
}

export function PolicyStatusBadge({ status, className }: { status: PolicyStatus; className?: string }) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium whitespace-nowrap',
        policyStyles[status],
        className,
      )}
    >
      {policyStatusLabel(status)}
    </span>
  )
}

export function PolicyTypeBadge({ type, className }: { type: PolicyType; className?: string }) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-md border border-slate-200 bg-slate-50 px-2 py-0.5 text-xs font-medium text-slate-700 whitespace-nowrap',
        className,
      )}
    >
      {policyTypeLabel(type)}
    </span>
  )
}
