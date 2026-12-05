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

  const startSession = useCallback(async (accessToken: string) => {
    // Une autre session (mot de passe ou PIN) peut avoir laissé des données en cache.
    queryClient.clear()
    tokenStore.set(accessToken)
    const me = await authApi.me()
    applyPreferredLanguage(me)
    setUser(me)
    setStatus('authenticated')
  }, [queryClient])

  const login = useCallback(
    async (email: string, password: string) => startSession((await authApi.login(email, password)).accessToken),
    [startSession],
  )

  const pinLogin = useCallback(
    async (employeeNumber: string, pin: string) =>
      startSession((await authApi.pinLogin(employeeNumber, pin)).accessToken),
    [startSession],
  )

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
      pinLogin,
      logout,
      hasPermission: (...permissions: Permission[]) =>
        !!user && permissions.some((permission) => user.permissions.includes(permission)),
    }),
    [status, user, login, pinLogin, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
