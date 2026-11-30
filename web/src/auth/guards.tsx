import type { ReactNode } from 'react'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Navigate, useLocation } from 'react-router-dom'
import type { Permission } from '@/lib/types'
import { useAuth } from './useAuth'

export function RequireAuth({ children }: { children: ReactNode }) {
  const { status } = useAuth()
  const location = useLocation()
  const { t } = useTranslation()

  if (status === 'loading') {
    return (
      <div className="flex min-h-screen items-center justify-center gap-2 text-muted-foreground" role="status">
        <Loader2 className="size-5 animate-spin" aria-hidden />
        {t('common.loading')}
      </div>
    )
  }
  if (status === 'anonymous') {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return <>{children}</>
}

/**
 * Masque une page à qui n'a pas la permission. Confort d'interface uniquement :
 * le contrôle qui fait foi est côté API (@PreAuthorize).
 */
export function RequirePermission({ permission, children }: { permission: Permission; children: ReactNode }) {
  const { hasPermission } = useAuth()
  const { t } = useTranslation()

  if (!hasPermission(permission)) {
    return (
      <div className="mx-auto max-w-xl p-8 text-center">
        <h1 className="text-xl font-semibold">{t('errors.forbiddenTitle')}</h1>
        <p className="mt-2 text-muted-foreground">{t('errors.ACCESS_DENIED')}</p>
      </div>
    )
  }
  return <>{children}</>
}
