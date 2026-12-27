import axios from 'axios'
import { api } from '@/api/client'
import type { User } from '@/types/auth'

export interface LoginPayload {
  email: string
  password: string
}

export interface RegisterPayload {
  firstName: string
  lastName: string
  email: string
  password: string
}

export async function fetchMe(): Promise<User | null> {
  try {
    const response = await api.get<User>('/api/v1/auth/me')
    return response.data
  } catch (error) {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      return null
    }
    throw error
  }
}

export async function login(payload: LoginPayload): Promise<User> {
  const response = await api.post<User>('/api/v1/auth/login', payload)
  return response.data
}

export async function register(payload: RegisterPayload): Promise<User> {
  const response = await api.post<User>('/api/v1/auth/register', payload)
  return response.data
}

export async function logout(): Promise<void> {
  await api.post('/api/v1/auth/logout')
}

export async function fetchHealth(): Promise<'UP' | 'DOWN'> {
  const response = await api.get<{ status: string }>('/actuator/health')
  return response.data.status === 'UP' ? 'UP' : 'DOWN'
}
