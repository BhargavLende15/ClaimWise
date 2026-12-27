import type { ReactNode } from 'react'
import { Navigate } from 'react-router-dom'
import { Loader2 } from 'lucide-react'
import { useAuth } from '@/features/auth/AuthProvider'
import type { RoleName } from '@/types/auth'
import { ForbiddenPage } from '@/pages/ForbiddenPage'

export function FullPageStatus({ title, action }: { title: string; action?: ReactNode }) {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-slate-100 text-slate-700">
      <Loader2 className="h-6 w-6 animate-spin text-blue-700" />
      <p>{title}</p>
      {action}
    </div>
  )
}

export function RequireAuth({ children }: { children: ReactNode }) {
  const { user, isLoading, isError, refresh } = useAuth()
  if (isLoading) {
    return <FullPageStatus title="Checking your session" />
  }
  if (isError) {
    return (
      <FullPageStatus
        title="ClaimWise could not confirm your session"
        action={
          <button className="text-sm font-medium text-blue-700" onClick={() => void refresh()}>
            Try again
          </button>
        }
      />
    )
  }
  if (!user) {
    return <Navigate to="/login" replace />
  }
  return children
}

export function GuestOnly({ children }: { children: ReactNode }) {
  const { user, isLoading } = useAuth()
  if (isLoading) {
    return <FullPageStatus title="Checking your session" />
  }
  if (user) {
    return <Navigate to="/app" replace />
  }
  return children
}

export function RequireRole({ role, children }: { role: RoleName; children: ReactNode }) {
  const { user } = useAuth()
  if (!user || user.role !== role) {
    return <ForbiddenPage />
  }
  return children
}

export function RequireAnyRole({ roles, children }: { roles: RoleName[]; children: ReactNode }) {
  const { user } = useAuth()
  if (!user || !roles.includes(user.role)) {
    return <ForbiddenPage />
  }
  return children
}
