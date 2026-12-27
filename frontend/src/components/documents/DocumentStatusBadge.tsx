import { CheckCircle2, Clock, Loader2, XCircle } from 'lucide-react'
import { cn } from '@/lib/utils'
import type { DocumentProcessingStatus } from '@/types/document'

const config: Record<
  DocumentProcessingStatus,
  { label: string; className: string; icon: typeof CheckCircle2 }
> = {
  PENDING: {
    label: 'Pending',
    className: 'border-slate-200 bg-slate-100 text-slate-700',
    icon: Clock,
  },
  PROCESSING: {
    label: 'Processing',
    className: 'border-blue-200 bg-blue-50 text-blue-700',
    icon: Loader2,
  },
  COMPLETED: {
    label: 'Extracted',
    className: 'border-emerald-200 bg-emerald-50 text-emerald-800',
    icon: CheckCircle2,
  },
  FAILED: {
    label: 'Extraction failed',
    className: 'border-red-200 bg-red-50 text-red-700',
    icon: XCircle,
  },
}

export function DocumentStatusBadge({ status }: { status: DocumentProcessingStatus }) {
  const { label, className, icon: Icon } = config[status]
  return (
    <span className={cn('inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-xs font-medium', className)}>
      <Icon className={cn('h-3 w-3', status === 'PROCESSING' && 'animate-spin')} aria-hidden="true" />
      {label}
    </span>
  )
}
