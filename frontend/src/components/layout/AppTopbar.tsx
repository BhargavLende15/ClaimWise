import { LogOut } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { NotificationBell } from '@/components/layout/NotificationBell'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/features/auth/AuthProvider'
import { roleLabel } from '@/utils/roles'

export function AppTopbar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  if (!user) {
    return null
  }

  return (
    <header className="flex items-center justify-between border-b border-slate-200 bg-white px-4 py-3 sm:px-6">
      <div>
        <p className="text-sm text-slate-500">Signed in as</p>
        <p className="text-sm font-medium text-slate-900">
          {user.firstName} {user.lastName}
        </p>
      </div>
      <div className="flex items-center gap-3">
        <NotificationBell />
        <span className="rounded-full bg-blue-50 px-3 py-1 text-xs font-medium text-blue-800">
          {roleLabel(user.role)}
        </span>
        <Button
          variant="outline"
          size="sm"
          onClick={() => {
            void logout().finally(() => navigate('/login', { replace: true }))
          }}
        >
          <LogOut className="h-4 w-4" aria-hidden="true" />
          Log out
        </Button>
      </div>
    </header>
  )
}
