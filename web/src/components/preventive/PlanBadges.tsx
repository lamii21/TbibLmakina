import { useTranslation } from 'react-i18next'
import { StatusBadge } from '@/components/StatusBadge'
import { formatDate, formatNumber } from '@/lib/format'
import { dayKey } from '@/lib/planning'
import { DUE_STATE_TONES, dueState, overdueLabel } from '@/lib/preventive'
import type { PlanSummary } from '@/lib/types'

/** Badge d'échéance d'un plan : en retard (rouge), à générer (orange), bientôt, à jour, inactif. */
export function PlanDueBadge({ plan }: { plan: Pick<PlanSummary, 'active' | 'schedule'> }) {
  const { t } = useTranslation()
  const state = dueState(plan, dayKey(new Date()))
  return <StatusBadge tone={DUE_STATE_TONES[state]}>{t(`preventive.due.${state}`)}</StatusBadge>
}

/** Prochaine échéance et retard éventuel (« 12/12/2026 · en retard de 3 jours »). */
export function PlanDueText({ plan }: { plan: PlanSummary }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const s = plan.schedule
  const late = s.overdue ? overdueLabel(s, plan.meter?.unit, t, lang) : ''
  return (
    <span className="flex flex-col">
      <span>
        {s.effectiveDueDate
          ? formatDate(s.effectiveDueDate, lang)
          : s.nextDueMeterValue !== null && plan.meter
            ? <>{t('preventive.atMeter')} <bdi dir="ltr">{formatNumber(s.nextDueMeterValue, lang, 1)} {plan.meter.unit}</bdi></>
            : '—'}
      </span>
      {late && <span className="text-xs font-medium text-destructive">{late}</span>}
      {!late && s.reason && plan.triggerType === 'MIXED' && (
        <span className="text-xs text-muted-foreground">{t(`preventive.reason.${s.reason}`)}</span>
      )}
    </span>
  )
}
