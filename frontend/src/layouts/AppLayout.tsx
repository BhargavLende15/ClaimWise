import { Outlet } from 'react-router-dom'
import { AppSidebar } from '@/components/layout/AppSidebar'
import { AppTopbar } from '@/components/layout/AppTopbar'
import { useAuth } from '@/features/auth/AuthProvider'

export function AppLayout() {
  const { user } = useAuth()
  if (!user) {
    return null
  }

  return (
    <div className="min-h-screen lg:grid lg:grid-cols-[16rem_1fr]">
      <AppSidebar role={user.role} />
      <div className="flex min-h-screen flex-col">
        <AppTopbar />
        <main className="flex-1 px-4 py-6 sm:px-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
