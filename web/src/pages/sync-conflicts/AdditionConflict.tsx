import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { Ltr } from './Ltr'
import { formatDateTime, formatNumber } from '@/lib/format'
import { formatMinutes } from '@/lib/interventions'
import { additionCause } from '@/lib/syncConflicts'
import type { SyncConflict } from '@/lib/types'

/** Temps, photo ou pièce ajouté après la clôture, l'annulation ou le retrait du technicien (LATE_ADDITION). */
export function AdditionConflict({ conflict }: { conflict: SyncConflict }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const s = conflict.subject
  const cause = additionCause(conflict)
  return (
    <div className="flex flex-col gap-3 text-sm">
      <p>
        {cause === 'REMOVED'
          ? t('syncConflicts.causes.REMOVED', {
              name: conflict.technician?.name ?? '—',
              date: s?.removedAt ? formatDateTime(s.removedAt, lang) : '—',
            })
          : t(`syncConflicts.causes.${cause}`)}
      </p>
      {s && (
        <div className="rounded-md border p-3">
          <p className="font-medium">{t(`syncConflicts.entities.${s.entity}`)}</p>
          {s.entity === 'LABOR' && (
            <p>
              {t('syncConflicts.laborRange', {
                start: formatDateTime(s.startedAt, lang),
                end: formatDateTime(s.finishedAt, lang),
              })}{' '}
              · <Ltr>{formatMinutes(s.minutes, t)}</Ltr>
            </p>
          )}
          {s.entity === 'ATTACHMENT' && (
            <p>
              {s.attachmentKind ? t(`workOrders.photos.kinds.${s.attachmentKind}`) : null}
              {s.fileName && (
                <>
                  {' · '}
                  <Ltr className="font-mono text-xs">{s.fileName}</Ltr>
                </>
              )}
            </p>
          )}
          {s.entity === 'STOCK_MOVEMENT' && (
            <p>
              {t(`syncConflicts.movement.${s.movementType ?? 'ISSUE'}`)} :{' '}
              <Ltr>
                {formatNumber(s.quantity, lang)} {s.unit ?? ''}
              </Ltr>{' '}
              × <Ltr className="font-mono">{s.partReference ?? '—'}</Ltr> {s.partName}
            </p>
          )}
          {s.discarded && <p className="mt-1 text-muted-foreground">{t('syncConflicts.discarded')}</p>}
        </div>
      )}
      {s?.entity === 'STOCK_MOVEMENT' && (
        <Link to={`/work-orders/${conflict.workOrderId}?tab=parts`} className="underline">
          {t('syncConflicts.openParts')}
        </Link>
      )}
    </div>
  )
}
