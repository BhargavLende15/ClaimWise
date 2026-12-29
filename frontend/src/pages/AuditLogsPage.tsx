import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchAuditEvents } from '@/api/workflow'
import { Alert } from '@/components/common/Alert'
import { EmptyState } from '@/components/common/EmptyState'
import { Pagination } from '@/components/common/Pagination'
import { Select } from '@/components/ui/select'
import { formatDateTime } from '@/utils/format'
import { roleLabel } from '@/utils/roles'

const ACTIONS = [
  'CLAIM_CREATED',
  'CLAIM_SUBMITTED',
  'CLAIM_RESUBMITTED',
  'STATUS_TRANSITION',
  'INFO_REQUESTED',
  'INVESTIGATION_ESCALATED',
  'INVESTIGATION_COMPLETED',
  'CLAIM_APPROVED',
  'CLAIM_REJECTED',
  'CLAIM_SETTLED',
  'OFFICER_ASSIGNED',
  'INVESTIGATOR_ASSIGNED',
  'NOTE_ADDED',
]

export function AuditLogsPage() {
  const [action, setAction] = useState('')
  const [page, setPage] = useState(0)

  const events = useQuery({
    queryKey: ['audit-events', { action, page }],
    queryFn: () => fetchAuditEvents({ action, page, size: 20 }),
  })

  return (
    <div className="mx-auto flex max-w-6xl flex-col gap-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Audit Logs</h1>
          <p className="mt-1 text-sm text-slate-600">
            Immutable, append-only record of claim lifecycle events, assignments, notes, and decisions.
          </p>
        </div>
        <div className="w-56">
          <Select
            aria-label="Filter by action"
            value={action}
            onChange={(e) => {
              setAction(e.target.value)
              setPage(0)
            }}
          >
            <option value="">All actions</option>
            {ACTIONS.map((a) => (
              <option key={a} value={a}>
                {a}
              </option>
            ))}
          </Select>
        </div>
      </div>

      {events.isLoading ? (
        <div className="h-56 animate-pulse rounded-xl bg-white" />
      ) : events.isError ? (
        <Alert>Audit logs could not be loaded.</Alert>
      ) : events.data && events.data.content.length === 0 ? (
        <EmptyState
          title="No audit events match your filter"
          description="Events will be recorded automatically as users submit, assign, and decide claims."
        />
      ) : events.data ? (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
          <div className="overflow-x-auto">
            <table className="min-w-full text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-4 py-3 font-medium">Action</th>
                  <th className="px-4 py-3 font-medium">Actor</th>
                  <th className="px-4 py-3 font-medium">Claim</th>
                  <th className="px-4 py-3 font-medium">Reason / detail</th>
                  <th className="px-4 py-3 font-medium">Timestamp</th>
                </tr>
              </thead>
              <tbody>
                {events.data.content.map((ev) => (
                  <tr key={ev.id} className="border-t border-slate-100">
                    <td className="px-4 py-3 font-mono text-xs font-semibold text-slate-800 whitespace-nowrap">
                      {ev.action}
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <p className="font-medium text-slate-900">
                        {ev.actor.firstName} {ev.actor.lastName}
                      </p>
                      <p className="text-xs text-slate-500">{roleLabel(ev.actorRole)}</p>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      {ev.claimId ? (
                        <Link to={`/app/claims/${ev.claimId}`} className="text-xs font-medium text-blue-700 hover:underline">
                          View claim →
                        </Link>
                      ) : (
                        '—'
                      )}
                    </td>
                    <td className="max-w-md px-4 py-3 text-xs text-slate-700">{ev.reason ?? '—'}</td>
                    <td className="px-4 py-3 text-xs text-slate-500 whitespace-nowrap">
                      {formatDateTime(ev.occurredAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination
            page={events.data.page}
            totalPages={events.data.totalPages}
            totalElements={events.data.totalElements}
            label="events"
            onPageChange={setPage}
          />
        </div>
      ) : null}
    </div>
  )
}
