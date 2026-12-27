import { api } from '@/api/client'
import type { PageResponse, RoleName, User, WorkspaceHome } from '@/types/auth'

const homePaths: Record<RoleName, string> = {
  CUSTOMER: '/api/v1/customer/home',
  CLAIM_OFFICER: '/api/v1/officer/home',
  INVESTIGATOR: '/api/v1/investigator/home',
  ADMIN: '/api/v1/admin/home',
}

export function workspaceHomePath(role: RoleName) {
  return homePaths[role]
}

export async function fetchWorkspaceHome(role: RoleName): Promise<WorkspaceHome> {
  const response = await api.get<WorkspaceHome>(workspaceHomePath(role))
  return response.data
}

export async function fetchUsers(page: number, size: number): Promise<PageResponse<User>> {
  const response = await api.get<PageResponse<User>>('/api/v1/admin/users', {
    params: { page, size },
  })
  return response.data
}
