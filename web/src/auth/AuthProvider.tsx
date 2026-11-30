import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import i18n from '@/i18n'
import { authApi } from '@/lib/endpoints'
import { onSessionExpired, refreshAccessToken, tokenStore } from '@/lib/http'
import type { Me, Permission } from '@/lib/types'
import { AuthContext, type AuthContextValue, type AuthStatus } from './context'

function applyPreferredLanguage(user: Me) {
  if (user.preferredLanguage !== 'en' && i18n.resolvedLanguage !== user.preferredLanguage) {
    void i18n.changeLanguage(user.preferredLanguage)
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [status, setStatus] = useState<AuthStatus>('loading')
  const [user, setUser] = useState<Me | null>(null)

  const endSession = useCallback(() => {
    tokenStore.set(null)
    setUser(null)
    setStatus('anonymous')
    queryClient.clear()
  }, [queryClient])

  // Au chargement : restaure la session à partir du cookie de refresh (si présent).
  useEffect(() => {
    let cancelled = false
    void (async () => {
      const token = await refreshAccessToken()
      if (!token) {
        if (!cancelled) setStatus('anonymous')
        return
      }
      try {
        const me = await authApi.me()
        if (!cancelled) {
          setUser(me)
          setStatus('authenticated')
        }
      } catch {
        if (!cancelled) endSession()
      }
    })()
    return () => {
      cancelled = true
    }
  }, [endSession])

  useEffect(() => onSessionExpired(endSession), [endSession])

  const login = useCallback(async (email: string, password: string) => {
    const tokens = await authApi.login(email, password)
    tokenStore.set(tokens.accessToken)
    const me = await authApi.me()
    applyPreferredLanguage(me)
    setUser(me)
    setStatus('authenticated')
  }, [])

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } finally {
      endSession()
    }
  }, [endSession])

  const value = useMemo<AuthContextValue>(
    () => ({
      status,
      user,
      login,
      logout,
      hasPermission: (...permissions: Permission[]) =>
        !!user && permissions.some((permission) => user.permissions.includes(permission)),
    }),
    [status, user, login, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
