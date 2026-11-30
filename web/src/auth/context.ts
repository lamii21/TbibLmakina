import { createContext } from 'react'
import type { Me, Permission } from '@/lib/types'

export type AuthStatus = 'loading' | 'authenticated' | 'anonymous'

export interface AuthContextValue {
  status: AuthStatus
  user: Me | null
  login: (email: string, password: string) => Promise<void>
  logout: () => Promise<void>
  hasPermission: (...permissions: Permission[]) => boolean
}

export const AuthContext = createContext<AuthContextValue | null>(null)
