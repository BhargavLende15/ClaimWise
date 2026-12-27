import type { RoleName } from '@/types/auth'

export function roleLabel(role: RoleName) {
  switch (role) {
    case 'CUSTOMER':
      return 'Customer'
    case 'CLAIM_OFFICER':
      return 'Claim officer'
    case 'INVESTIGATOR':
      return 'Investigator'
    case 'ADMIN':
      return 'Administrator'
  }
}

export interface NavItem {
  to: string
  label: string
  end?: boolean
}

export function navigationFor(role: RoleName): NavItem[] {
  const dashboard = { to: '/app', label: 'Dashboard', end: true }
  switch (role) {
    case 'CUSTOMER':
      return [
        dashboard,
        { to: '/app/policies', label: 'Policies' },
        { to: '/app/claims', label: 'My Claims', end: true },
        { to: '/app/claims/new', label: 'Submit Claim' },
        { to: '/app/notifications', label: 'Notifications' },
      ]
    case 'CLAIM_OFFICER':
      return [
        dashboard,
        { to: '/app/claims', label: 'Claims Queue' },
        { to: '/app/analytics', label: 'Analytics' },
        { to: '/app/fraud', label: 'Fraud Risk' },
        { to: '/app/workload', label: 'Workload' },
        { to: '/app/audit-logs', label: 'Audit Logs' },
        { to: '/app/policies', label: 'Policies' },
        { to: '/app/notifications', label: 'Notifications' },
      ]
    case 'INVESTIGATOR':
      return [
        dashboard,
        { to: '/app/claims', label: 'Cases' },
        { to: '/app/analytics', label: 'Analytics' },
        { to: '/app/fraud', label: 'Fraud Risk' },
        { to: '/app/policies', label: 'Policies' },
        { to: '/app/notifications', label: 'Notifications' },
      ]
    case 'ADMIN':
      return [
        dashboard,
        { to: '/app/claims', label: 'Claims' },
        { to: '/app/analytics', label: 'Analytics' },
        { to: '/app/fraud', label: 'Fraud Risk' },
        { to: '/app/workload', label: 'Workload' },
        { to: '/app/audit-logs', label: 'Audit Logs' },
        { to: '/app/policies', label: 'Policies' },
        { to: '/app/users', label: 'Users' },
        { to: '/app/notifications', label: 'Notifications' },
      ]
  }
}
