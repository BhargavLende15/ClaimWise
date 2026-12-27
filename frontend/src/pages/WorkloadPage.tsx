import { useQuery } from '@tanstack/react-query'
import { AlertCircle, Shield, Users } from 'lucide-react'
import { fetchStaffWorkload } from '@/api/workflow'
import { Alert } from '@/components/common/Alert'
import { StatCard } from '@/components/common/StatCard'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import type { MemberWorkload } from '@/types/workflow'

export function WorkloadPage() {
  const workload = useQuery({
    queryKey: ['staff-workload'],
    queryFn: fetchStaffWorkload,
  })

  return (
    <div className="mx-auto flex max-w-6xl flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Team Workload</h1>
        <p className="mt-1 text-sm text-slate-600">
          Live active queue counts across claim officers and investigators to help balance assignments.
        </p>
      </div>

      {workload.isLoading ? (
        <div className="h-48 animate-pulse rounded-xl bg-white" />
      ) : workload.isError ? (
        <Alert>Workload metrics could not be loaded.</Alert>
      ) : workload.data ? (
        <>
          <div className="grid gap-4 sm:grid-cols-3">
            <StatCard
              label="Unassigned claims"
              value={workload.data.unassignedClaims}
              icon={<AlertCircle className="h-5 w-5" aria-hidden="true" />}
              tone="amber"
            />
            <StatCard
              label="Active claim officers"
              value={workload.data.officers.length}
              icon={<Users className="h-5 w-5" aria-hidden="true" />}
              tone="blue"
            />
            <StatCard
              label="Active investigators"
              value={workload.data.investigators.length}
              icon={<Shield className="h-5 w-5" aria-hidden="true" />}
              tone="purple"
            />
          </div>

          <div className="grid gap-6 md:grid-cols-2">
            <WorkloadTable
              title="Claim officers"
              description="Open claims vs total assigned historically"
              members={workload.data.officers}
            />
            <WorkloadTable
              title="Investigators"
              description="Active INVESTIGATION_REQUIRED cases vs total assigned"
              members={workload.data.investigators}
            />
          </div>
        </>
      ) : null}
    </div>
  )
}

function WorkloadTable({
  title,
  description,
  members,
}: {
  title: string
  description: string
  members: MemberWorkload[]
}) {
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">{title}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent className="px-0 pb-0 pt-3">
        {members.length === 0 ? (
          <p className="px-6 pb-6 text-sm text-slate-500">No active team members found.</p>
        ) : (
          <table className="min-w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-2.5 font-medium">Member</th>
                <th className="px-4 py-2.5 font-medium text-right">Active</th>
                <th className="px-4 py-2.5 font-medium text-right">Total</th>
              </tr>
            </thead>
            <tbody>
              {members.map((m) => (
                <tr key={m.userId} className="border-t border-slate-100">
                  <td className="px-4 py-3">
                    <p className="font-medium text-slate-900">{m.name}</p>
                    <p className="text-xs text-slate-500">{m.email}</p>
                  </td>
                  <td className="px-4 py-3 text-right font-semibold text-blue-800">{m.activeCount}</td>
                  <td className="px-4 py-3 text-right text-slate-600">{m.totalAssignedCount}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </CardContent>
    </Card>
  )
}
