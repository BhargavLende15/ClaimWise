import { NavLink } from 'react-router-dom'
import {
  Activity,
  BarChart3,
  Bell,
  ClipboardCheck,
  FilePlus2,
  FileText,
  FolderSearch,
  LayoutDashboard,
  Shield,
  ShieldAlert,
  ShieldCheck,
  Users,
} from 'lucide-react'
import { cn } from '@/lib/utils'
import { navigationFor } from '@/utils/roles'
import type { RoleName } from '@/types/auth'

const icons = {
  Dashboard: LayoutDashboard,
  Policies: Shield,
  'My Claims': FileText,
  'Submit Claim': FilePlus2,
  'Claims Queue': FileText,
  Claims: FileText,
  Cases: FolderSearch,
  Analytics: BarChart3,
  'Fraud Risk': ShieldAlert,
  Workload: Activity,
  'Audit Logs': ClipboardCheck,
  Notifications: Bell,
  Users: Users,
}

export function AppSidebar({ role }: { role: RoleName }) {
  const items = navigationFor(role)
  return (
    <aside className="flex w-full flex-col bg-navy-900 text-white lg:min-h-screen lg:w-64">
      <div className="flex items-center gap-3 px-5 py-5">
        <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-700">
          <ShieldCheck className="h-5 w-5" aria-hidden="true" />
        </span>
        <div>
          <p className="text-base font-semibold">ClaimWise</p>
          <p className="text-xs text-slate-300">Claims workspace</p>
        </div>
      </div>
      <nav className="flex gap-2 px-3 pb-4 lg:flex-col" aria-label="Primary">
        {items.map((item) => {
          const Icon = icons[item.label as keyof typeof icons] ?? LayoutDashboard
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-2 rounded-md px-3 py-2 text-sm text-slate-200 hover:bg-white/10',
                  isActive && 'bg-white/15 font-medium text-white',
                )
              }
            >
              <Icon className="h-4 w-4" aria-hidden="true" />
              {item.label}
            </NavLink>
          )
        })}
      </nav>
    </aside>
  )
}
