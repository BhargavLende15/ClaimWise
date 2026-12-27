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
  if (role === 'ADMIN') {
    return [dashboard, { to: '/app/users', label: 'Users' }]
  }
  return [dashboard]
}
