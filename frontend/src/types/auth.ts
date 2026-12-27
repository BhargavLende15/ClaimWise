export type RoleName = 'CUSTOMER' | 'CLAIM_OFFICER' | 'INVESTIGATOR' | 'ADMIN'

export interface User {
  id: string
  email: string
  firstName: string
  lastName: string
  role: RoleName
  enabled: boolean
  createdAt: string
}

export interface WorkspaceHome {
  title: string
  message: string
  role: RoleName
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface FieldError {
  field: string
  message: string
}

export interface ApiErrorBody {
  message?: string
  fieldErrors?: FieldError[]
}
