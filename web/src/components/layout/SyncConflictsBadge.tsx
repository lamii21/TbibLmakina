import { useQuery } from '@tanstack/react-query'
import { RefreshCwOff } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { Button } from '@/components/ui/button'
import { syncConflictsApi } from '@/lib/endpoints'
import { NOTIFICATION_POLL_MS } from '@/lib/interventions'

/**
 * Pastille des conflits de synchronisation ouverts (ADR 0015), à côté de la cloche : réservée aux
 * responsables (WORK_ORDER_VALIDATE), sondage toutes les 30 s. Rien n'est affiché sans conflit.
 */
export function SyncConflictsBadge() {
  const { t } = useTranslation()
  const { hasPermission } = useAuth()
  const allowed = hasPermission('WORK_ORDER_VALIDATE')
  const query = useQuery({
    queryKey: ['sync-conflicts', 'count'],
    queryFn: () => syncConflictsApi.openCount(),
    refetchInterval: NOTIFICATION_POLL_MS,
    enabled: allowed,
  })
  const count = query.data ?? 0
  if (!allowed || count === 0) return null
  return (
    <Button variant="ghost" size="sm" asChild className="relative">
      <Link to="/sync-conflicts" aria-label={t('syncConflicts.badge', { count })}>
        <RefreshCwOff className="size-5 text-brand-orange" aria-hidden />
        <span
          aria-hidden
          className="absolute -top-0.5 end-0.5 min-w-5 rounded-full bg-brand-orange px-1 text-center text-xs font-bold leading-5 text-white"
        >
          {count > 99 ? '99+' : count}
        </span>
      </Link>
    </Button>
  )
}
