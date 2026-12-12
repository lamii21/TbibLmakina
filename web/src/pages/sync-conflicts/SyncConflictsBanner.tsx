import { useQuery } from '@tanstack/react-query'
import { RefreshCwOff } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { syncConflictsApi } from '@/lib/endpoints'

/** Bandeau de la fiche OT : conflits de synchronisation ouverts sur cet OT, lien vers la liste filtrée. */
export function SyncConflictsBanner({ workOrderId }: { workOrderId: string }) {
  const { t } = useTranslation()
  const { hasPermission } = useAuth()
  const allowed = hasPermission('WORK_ORDER_VALIDATE')
  const query = useQuery({
    queryKey: ['sync-conflicts', 'count', workOrderId],
    queryFn: () => syncConflictsApi.openCount(workOrderId),
    enabled: allowed,
  })
  const count = query.data ?? 0
  if (!allowed || count === 0) return null
  return (
    <div
      role="status"
      className="flex flex-wrap items-center gap-2 rounded-md border border-brand-orange/50 bg-brand-orange/10 p-3 text-sm"
    >
      <RefreshCwOff className="size-4 text-brand-orange" aria-hidden />
      <span>{t('syncConflicts.banner', { count })}</span>
      <Link to={`/sync-conflicts?workOrderId=${workOrderId}`} className="font-medium underline">
        {t('syncConflicts.bannerLink')}
      </Link>
    </div>
  )
}
