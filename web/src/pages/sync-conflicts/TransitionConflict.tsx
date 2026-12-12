import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { formatDateTime } from '@/lib/format'
import type { SyncConflict, WorkOrderStatus } from '@/lib/types'

/** Transition du technicien refusée : retour en arrière au bureau (STATUS_ROLLBACK) ou OT annulé (CANCELLED_WORK). */
export function TransitionConflict({ conflict }: { conflict: SyncConflict }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const payload = conflict.payload ?? {}
  const occurredAt = typeof payload.occurredAt === 'string' ? payload.occurredAt : null
  const restartedAt = typeof payload.machineRestartedAt === 'string' ? payload.machineRestartedAt : null
  return (
    <div className="grid gap-3 sm:grid-cols-2">
      <section className="rounded-md border p-3" aria-labelledby={`office-${conflict.id}`}>
        <h3 id={`office-${conflict.id}`} className="mb-2 text-sm font-semibold">{t('syncConflicts.office')}</h3>
        <p className="text-sm">
          {t(conflict.kind === 'CANCELLED_WORK' ? 'syncConflicts.officeCancelled' : 'syncConflicts.officeRollback')}
        </p>
        <p className="mt-2 flex flex-wrap items-center gap-2 text-sm">
          {t('syncConflicts.statusAtConflict')}
          {conflict.serverValue && <WorkOrderStatusBadge status={conflict.serverValue as WorkOrderStatus} />}
        </p>
        <Link to={`/work-orders/${conflict.workOrderId}?tab=history`} className="mt-2 inline-block text-sm underline">
          {t('syncConflicts.seeHistory')}
        </Link>
      </section>
      <section className="rounded-md border p-3" aria-labelledby={`mobile-${conflict.id}`}>
        <h3 id={`mobile-${conflict.id}`} className="mb-2 text-sm font-semibold">
          {t('syncConflicts.technicianWork', { name: conflict.technician?.name ?? '—' })}
        </h3>
        <p className="flex flex-wrap items-center gap-2 text-sm">
          {t('syncConflicts.technicianTarget')}
          {conflict.mobileValue && <WorkOrderStatusBadge status={conflict.mobileValue as WorkOrderStatus} />}
        </p>
        {occurredAt && (
          <p className="mt-1 text-sm">{t('syncConflicts.occurredAt', { date: formatDateTime(occurredAt, lang) })}</p>
        )}
        {restartedAt && (
          <p className="mt-1 text-sm">{t('syncConflicts.restartedAt', { date: formatDateTime(restartedAt, lang) })}</p>
        )}
      </section>
    </div>
  )
}
