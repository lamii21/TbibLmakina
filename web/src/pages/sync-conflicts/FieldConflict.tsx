import { TriangleAlert } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Ltr } from './Ltr'
import { currentValueChanged, fieldDisplay, outOfRange } from '@/lib/syncConflicts'
import type { FailureCodeRef, SyncConflict } from '@/lib/types'

/** Champ du rapport ou d'une étape de gamme modifié des deux côtés (FIELD) ou arrivé trop tard (LATE_UPDATE). */
export function FieldConflict({ conflict, codes }: { conflict: SyncConflict; codes: Map<string, FailureCodeRef> }) {
  const { t, i18n } = useTranslation()
  const display = fieldDisplay(conflict)

  const render = (value: string | null) => {
    if (value == null || value === '') return <span className="italic text-muted-foreground">{t('syncConflicts.emptyValue')}</span>
    switch (display) {
      case 'code': {
        const code = codes.get(value)
        if (!code) return <Ltr>{value}</Ltr>
        const label = i18n.resolvedLanguage === 'ar' && code.labelAr ? code.labelAr : code.labelFr
        return (
          <span>
            <Ltr className="font-mono">{code.code}</Ltr> · {label}
          </span>
        )
      }
      case 'checkbox':
        return <span>{value === 'true' ? t('syncConflicts.checked') : t('syncConflicts.unchecked')}</span>
      case 'measure': {
        const out = outOfRange(value, conflict.task)
        return (
          <span className={out ? 'font-semibold text-destructive' : undefined}>
            <Ltr>
              {value} {conflict.task?.unit ?? ''}
            </Ltr>
            {out && <span> ({t('syncConflicts.outOfRange')})</span>}
          </span>
        )
      }
      default:
        return <span className="whitespace-pre-wrap">{value}</span>
    }
  }

  const rows: [string, string | null][] = [
    ['base', conflict.baseValue],
    ['mobile', conflict.mobileValue],
    ['server', conflict.serverValue],
  ]
  return (
    <div className="flex flex-col gap-3">
      {conflict.kind === 'LATE_UPDATE' && (
        <p className="flex items-start gap-2 rounded-md border border-warning/40 bg-warning/10 p-2 text-sm" role="note">
          <TriangleAlert className="mt-0.5 size-4 shrink-0 text-warning" aria-hidden />
          {conflict.workOrderStatus === 'CLOSED' ? t('syncConflicts.closedWarning') : t('syncConflicts.lateUpdateHint')}
        </p>
      )}
      <p className="text-sm font-medium">
        {conflict.task ? t('syncConflicts.taskField', { label: conflict.task.label, field: t(`syncConflicts.fields.${conflict.field}`) })
          : t(`syncConflicts.fields.${conflict.field}`)}
      </p>
      <dl className="grid gap-2 text-sm sm:grid-cols-[max-content_1fr]">
        {rows.map(([key, value]) => (
          <div key={key} className="contents">
            <dt className="text-muted-foreground">{t(`syncConflicts.values.${key}`)}</dt>
            <dd>{render(value)}</dd>
          </div>
        ))}
        {currentValueChanged(conflict) && (
          <div className="contents">
            <dt className="font-semibold text-warning">{t('syncConflicts.values.current')}</dt>
            <dd>
              {render(conflict.currentValue)}
              <p className="text-xs text-warning" role="note">{t('syncConflicts.currentChanged')}</p>
            </dd>
          </div>
        )}
      </dl>
    </div>
  )
}
