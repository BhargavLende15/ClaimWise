import { useQuery, useQueryClient } from '@tanstack/react-query'
import { createContext, useContext, useEffect, type ReactNode } from 'react'
import { fetchMe, login as loginRequest, logout as logoutRequest, register as registerRequest, type LoginPayload, type RegisterPayload } from '@/api/auth'
import type { User } from '@/types/auth'

interface AuthContextValue {
  user: User | null
  isLoading: boolean
  isError: boolean
  login: (payload: LoginPayload) => Promise<User>
  register: (payload: RegisterPayload) => Promise<User>
  logout: () => Promise<void>
  refresh: () => Promise<unknown>
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const meQuery = useQuery({
    queryKey: ['me'],
    queryFn: fetchMe,
    retry: false,
    staleTime: 60_000,
  })

  useEffect(() => {
    const onExpired = () => {
      queryClient.setQueryData(['me'], null)
    }
    window.addEventListener('claimwise:session-expired', onExpired)
    return () => window.removeEventListener('claimwise:session-expired', onExpired)
  }, [queryClient])

  const value: AuthContextValue = {
    user: meQuery.data ?? null,
    isLoading: meQuery.isLoading,
    isError: meQuery.isError,
    login: async (payload) => {
      const user = await loginRequest(payload)
      queryClient.setQueryData(['me'], user)
      return user
    },
    register: async (payload) => {
      const user = await registerRequest(payload)
      queryClient.setQueryData(['me'], user)
      return user
    },
    logout: async () => {
      await logoutRequest()
      queryClient.setQueryData(['me'], null)
      queryClient.removeQueries({ queryKey: ['workspace'] })
      queryClient.removeQueries({ queryKey: ['users'] })
    },
    refresh: () => meQuery.refetch(),
  }

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return context
}
