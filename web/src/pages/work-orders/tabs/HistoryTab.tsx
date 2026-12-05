import { useTranslation } from 'react-i18next'
import { WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { Card, CardContent } from '@/components/ui/card'
import { formatDateTime } from '@/lib/format'
import type { WorkOrderDetail } from '@/lib/types'

/** Frise des changements de statut (work_order_status_history), du plus ancien au plus récent. */
export function HistoryTab({ detail }: { detail: WorkOrderDetail }) {
  const { t, i18n } = useTranslation()
  const changes = [...detail.statusHistory].sort((a, b) => a.changedAt.localeCompare(b.changedAt))
  return (
    <Card>
      <CardContent className="pt-6">
        {changes.length === 0 ? (
          <p className="text-sm text-muted-foreground">{t('workOrders.history.empty')}</p>
        ) : (
          <ol className="relative flex flex-col gap-4 border-s-2 ps-6" aria-label={t('workOrders.history.label')}>
            {changes.map((change) => (
              <li key={change.id} className="relative">
                <span className="absolute -start-[1.95rem] top-1 size-3 rounded-full bg-brand-orange ring-4 ring-card" aria-hidden />
                <div className="flex flex-wrap items-center gap-2 text-sm">
                  {change.fromStatus && (
                    <>
                      <WorkOrderStatusBadge status={change.fromStatus} />
                      <span aria-label={t('workOrders.history.to')} className="rtl:rotate-180">→</span>
                    </>
                  )}
                  <WorkOrderStatusBadge status={change.toStatus} />
                </div>
                <p className="mt-1 text-xs text-muted-foreground">
                  {formatDateTime(change.changedAt, i18n.resolvedLanguage)} · {change.changedBy?.name ?? t('workOrders.history.system')}
                </p>
                {change.comment && <p className="mt-1 rounded-md bg-muted p-2 text-sm">{change.comment}</p>}
              </li>
            ))}
          </ol>
        )}
      </CardContent>
    </Card>
  )
}
