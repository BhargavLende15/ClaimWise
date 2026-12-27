import { ArrowRight, Clock, UserCheck } from 'lucide-react'
import { ClaimStatusBadge } from '@/components/common/StatusBadge'
import type { ClaimStatusHistoryEntry } from '@/types/claim'
import { formatDateTime } from '@/utils/format'
import { roleLabel } from '@/utils/roles'

export function ClaimStatusTimeline({ entries }: { entries: ClaimStatusHistoryEntry[] }) {
  if (entries.length === 0) {
    return <p className="text-sm text-slate-500">No status history recorded yet.</p>
  }

  return (
    <ol className="relative space-y-5 border-l border-slate-200 pl-6">
      {entries.map((entry) => {
        const isAssignmentOrNote = entry.fromStatus !== null && entry.fromStatus === entry.toStatus
        return (
          <li key={entry.id} className="relative">
            <span
              className="absolute -left-[31px] flex h-4 w-4 items-center justify-center rounded-full border-2 border-white bg-blue-600 ring-1 ring-blue-100"
              aria-hidden="true"
            />
            <div className="rounded-lg border border-slate-200 bg-slate-50/70 p-3">
              <div className="flex flex-wrap items-center gap-2">
                {isAssignmentOrNote ? (
                  <span className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-700">
                    <UserCheck className="h-3.5 w-3.5 text-blue-600" aria-hidden="true" />
                    Update recorded
                  </span>
                ) : (
                  <>
                    {entry.fromStatus ? (
                      <>
                        <ClaimStatusBadge status={entry.fromStatus} />
                        <ArrowRight className="h-3.5 w-3.5 text-slate-400" aria-hidden="true" />
                      </>
                    ) : null}
                    <ClaimStatusBadge status={entry.toStatus} />
                  </>
                )}
              </div>
              {entry.note ? <p className="mt-2 text-sm text-slate-700">{entry.note}</p> : null}
              <div className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-slate-500">
                <span>
                  {entry.changedBy.firstName} {entry.changedBy.lastName} ({roleLabel(entry.changedBy.role)})
                </span>
                <span className="inline-flex items-center gap-1">
                  <Clock className="h-3 w-3" aria-hidden="true" />
                  {formatDateTime(entry.changedAt)}
                </span>
              </div>
            </div>
          </li>
        )
      })}
    </ol>
  )
}
