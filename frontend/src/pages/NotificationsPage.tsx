import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Bell, CheckCheck } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchNotifications, markAllNotificationsRead, markNotificationRead } from '@/api/workflow'
import { Alert } from '@/components/common/Alert'
import { EmptyState } from '@/components/common/EmptyState'
import { Pagination } from '@/components/common/Pagination'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { formatDateTime } from '@/utils/format'

export function NotificationsPage() {
  const queryClient = useQueryClient()
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [page, setPage] = useState(0)

  const notifications = useQuery({
    queryKey: ['notifications', { unreadOnly, page }],
    queryFn: () => fetchNotifications(unreadOnly, page, 15),
  })

  const markReadMutation = useMutation({
    mutationFn: (id: string) => markNotificationRead(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
      void queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    },
  })

  const markAllMutation = useMutation({
    mutationFn: markAllNotificationsRead,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
      void queryClient.invalidateQueries({ queryKey: ['notifications-unread-count'] })
    },
  })

  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Notifications</h1>
          <p className="mt-1 text-sm text-slate-600">Status updates, information requests, assignments, and decisions.</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button
            size="sm"
            variant={unreadOnly ? 'default' : 'outline'}
            onClick={() => {
              setUnreadOnly((prev) => !prev)
              setPage(0)
            }}
          >
            {unreadOnly ? 'Showing unread' : 'Unread only'}
          </Button>
          <Button
            size="sm"
            variant="outline"
            disabled={markAllMutation.isPending}
            onClick={() => markAllMutation.mutate()}
          >
            <CheckCheck className="h-4 w-4" aria-hidden="true" />
            Mark all read
          </Button>
        </div>
      </div>

      {notifications.isLoading ? (
        <div className="h-48 animate-pulse rounded-xl bg-white" />
      ) : notifications.isError ? (
        <Alert>Notifications could not be loaded.</Alert>
      ) : notifications.data && notifications.data.content.length === 0 ? (
        <EmptyState
          title="You are all caught up"
          description={unreadOnly ? 'No unread notifications right now.' : 'Notifications about your claims and assignments will appear here.'}
        />
      ) : notifications.data ? (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
          <ul className="divide-y divide-slate-100">
            {notifications.data.content.map((item) => (
              <li
                key={item.id}
                className={cn(
                  'flex flex-wrap items-start justify-between gap-3 px-4 py-4',
                  !item.read && 'bg-blue-50/40',
                )}
              >
                <div className="flex min-w-0 flex-1 items-start gap-3">
                  <span
                    className={cn(
                      'mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full',
                      item.read ? 'bg-slate-100 text-slate-500' : 'bg-blue-100 text-blue-700',
                    )}
                  >
                    <Bell className="h-4 w-4" aria-hidden="true" />
                  </span>
                  <div className="min-w-0 space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <p className="text-sm font-semibold text-slate-900">{item.title}</p>
                      {!item.read ? (
                        <span className="h-2 w-2 rounded-full bg-blue-600" aria-label="Unread" />
                      ) : null}
                    </div>
                    <p className="text-sm text-slate-600">{item.message}</p>
                    <div className="flex flex-wrap items-center gap-3 text-xs text-slate-500">
                      <span>{formatDateTime(item.createdAt)}</span>
                      {item.claimId ? (
                        <Link to={`/app/claims/${item.claimId}`} className="font-medium text-blue-700 hover:underline">
                          Open claim →
                        </Link>
                      ) : null}
                    </div>
                  </div>
                </div>
                {!item.read ? (
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={markReadMutation.isPending}
                    onClick={() => markReadMutation.mutate(item.id)}
                  >
                    Mark read
                  </Button>
                ) : null}
              </li>
            ))}
          </ul>
          <Pagination
            page={notifications.data.page}
            totalPages={notifications.data.totalPages}
            totalElements={notifications.data.totalElements}
            label="notifications"
            onPageChange={setPage}
          />
        </div>
      ) : null}
    </div>
  )
}
