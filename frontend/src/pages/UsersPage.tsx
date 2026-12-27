import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { fetchUsers } from '@/api/workspace'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/ui/button'
import { roleLabel } from '@/utils/roles'

export function UsersPage() {
  const [page, setPage] = useState(0)
  const users = useQuery({
    queryKey: ['users', page],
    queryFn: () => fetchUsers(page, 10),
  })

  return (
    <div className="mx-auto flex max-w-5xl flex-col gap-4">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Users</h1>
        <p className="mt-1 text-sm text-slate-600">Registered accounts stored by the ClaimWise API.</p>
      </div>
      {users.isLoading ? <div className="h-48 animate-pulse rounded-xl bg-white" /> : null}
      {users.isError ? (
        <div className="space-y-3">
          <Alert>Users could not be loaded.</Alert>
          <Button variant="outline" onClick={() => void users.refetch()}>
            Try again
          </Button>
        </div>
      ) : null}
      {users.data ? (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
          {users.data.content.length === 0 ? (
            <p className="p-6 text-sm text-slate-600">No users have been registered yet.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="min-w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3 font-medium">Name</th>
                    <th className="px-4 py-3 font-medium">Email</th>
                    <th className="px-4 py-3 font-medium">Role</th>
                    <th className="px-4 py-3 font-medium">Status</th>
                  </tr>
                </thead>
                <tbody>
                  {users.data.content.map((user) => (
                    <tr key={user.id} className="border-t border-slate-100">
                      <td className="px-4 py-3 font-medium text-slate-900">
                        {user.firstName} {user.lastName}
                      </td>
                      <td className="px-4 py-3 text-slate-600">{user.email}</td>
                      <td className="px-4 py-3 text-slate-600">{roleLabel(user.role)}</td>
                      <td className="px-4 py-3 text-slate-600">{user.enabled ? 'Active' : 'Disabled'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <div className="flex items-center justify-between border-t border-slate-100 px-4 py-3 text-sm text-slate-600">
            <span>
              Page {users.data.page + 1} of {Math.max(users.data.totalPages, 1)} · {users.data.totalElements} users
            </span>
            <div className="flex gap-2">
              <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((current) => current - 1)}>
                Previous
              </Button>
              <Button
                variant="outline"
                size="sm"
                disabled={page + 1 >= users.data.totalPages}
                onClick={() => setPage((current) => current + 1)}
              >
                Next
              </Button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  )
}
