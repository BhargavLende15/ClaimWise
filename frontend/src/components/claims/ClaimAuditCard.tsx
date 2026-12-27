import { useQuery } from '@tanstack/react-query'
import { ShieldCheck } from 'lucide-react'
import { fetchClaimAuditEvents } from '@/api/workflow'
import { Alert } from '@/components/common/Alert'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { formatDateTime } from '@/utils/format'
import { roleLabel } from '@/utils/roles'

export function ClaimAuditCard({ claimId }: { claimId: string }) {
  const events = useQuery({
    queryKey: ['claim-audit', claimId],
    queryFn: () => fetchClaimAuditEvents(claimId),
  })

  return (
    <Card>
      <CardHeader className="pb-3">
        <CardTitle className="flex items-center gap-2 text-base">
          <ShieldCheck className="h-4 w-4 text-emerald-700" aria-hidden="true" />
          Immutable audit log
        </CardTitle>
        <CardDescription>Append-only compliance record of actors, actions, and reasons</CardDescription>
      </CardHeader>
      <CardContent>
        {events.isLoading ? (
          <div className="h-24 animate-pulse rounded-lg bg-slate-100" />
        ) : events.isError ? (
          <Alert>Audit events could not be loaded.</Alert>
        ) : events.data && events.data.length === 0 ? (
          <p className="text-xs text-slate-500">No audit events recorded for this claim yet.</p>
        ) : events.data ? (
          <div className="overflow-x-auto">
            <table className="min-w-full text-left text-xs">
              <thead className="bg-slate-50 text-[11px] uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-3 py-2 font-medium">Action</th>
                  <th className="px-3 py-2 font-medium">Actor</th>
                  <th className="px-3 py-2 font-medium">Reason</th>
                  <th className="px-3 py-2 font-medium">Time</th>
                </tr>
              </thead>
              <tbody>
                {events.data.map((ev) => (
                  <tr key={ev.id} className="border-t border-slate-100">
                    <td className="px-3 py-2 font-mono font-medium text-slate-800 whitespace-nowrap">{ev.action}</td>
                    <td className="px-3 py-2 text-slate-700 whitespace-nowrap">
                      {ev.actor.firstName} {ev.actor.lastName} ({roleLabel(ev.actorRole)})
                    </td>
                    <td className="px-3 py-2 text-slate-600">{ev.reason ?? '—'}</td>
                    <td className="px-3 py-2 text-slate-500 whitespace-nowrap">{formatDateTime(ev.occurredAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
