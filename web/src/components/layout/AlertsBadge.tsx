import { useQuery } from '@tanstack/react-query'
import { Siren } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { Button } from '@/components/ui/button'
import { alertsApi } from '@/lib/endpoints'
import { NOTIFICATION_POLL_MS } from '@/lib/interventions'

/**
 * Pastille des alertes de seuil nouvelles (EI-15, ADR 0011), à côté de la cloche : même droits que
 * les DI, même sondage toutes les 30 s.
 */
export function AlertsBadge() {
  const { t } = useTranslation()
  const { hasPermission } = useAuth()
  const allowed = hasPermission('WORK_REQUEST_READ_ALL')
  const query = useQuery({
    queryKey: ['alerts', 'summary'],
    queryFn: alertsApi.summary,
    refetchInterval: NOTIFICATION_POLL_MS,
    enabled: allowed,
  })
  if (!allowed) return null
  const count = query.data?.newCount ?? 0
  return (
    <Button variant="ghost" size="sm" asChild className="relative">
      <Link to="/alerts" aria-label={t('alerts.badge', { count })}>
        <Siren className={count > 0 ? 'size-5 text-destructive' : 'size-5'} aria-hidden />
        {count > 0 && (
          <span
            aria-hidden
            className="absolute -top-0.5 end-0.5 min-w-5 rounded-full bg-destructive px-1 text-center text-xs font-bold leading-5 text-white"
          >
            {count > 99 ? '99+' : count}
          </span>
        )}
      </Link>
    </Button>
  )
}
