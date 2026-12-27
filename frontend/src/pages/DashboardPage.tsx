import { useQuery } from '@tanstack/react-query'
import { fetchWorkspaceHome } from '@/api/workspace'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { useAuth } from '@/features/auth/AuthProvider'
import { roleLabel } from '@/utils/roles'

export function DashboardPage() {
  const { user } = useAuth()
  const home = useQuery({
    queryKey: ['workspace', user?.role],
    queryFn: () => fetchWorkspaceHome(user!.role),
    enabled: Boolean(user),
  })

  if (!user) {
    return null
  }

  return (
    <div className="mx-auto flex max-w-5xl flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Welcome, {user.firstName}</h1>
        <p className="mt-1 text-sm text-slate-600">Your {roleLabel(user.role).toLowerCase()} workspace</p>
      </div>
      {home.isLoading ? (
        <div className="h-28 animate-pulse rounded-xl bg-white" />
      ) : null}
      {home.isError ? (
        <div className="space-y-3">
          <Alert>The workspace summary could not be loaded.</Alert>
          <Button variant="outline" onClick={() => void home.refetch()}>
            Try again
          </Button>
        </div>
      ) : null}
      {home.data ? (
        <Card>
          <CardHeader>
            <CardTitle>{home.data.title}</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-sm leading-6 text-slate-600">{home.data.message}</p>
          </CardContent>
        </Card>
      ) : null}
      <div className="grid gap-4 sm:grid-cols-3">
        <InfoCard label="Email" value={user.email} />
        <InfoCard label="Role" value={roleLabel(user.role)} />
        <InfoCard label="Account" value={user.enabled ? 'Active' : 'Disabled'} />
      </div>
    </div>
  )
}

function InfoCard({ label, value }: { label: string; value: string }) {
  return (
    <Card>
      <CardContent className="space-y-1">
        <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</p>
        <p className="break-all text-sm font-medium text-slate-900">{value}</p>
      </CardContent>
    </Card>
  )
}
