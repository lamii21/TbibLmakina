import { useQuery } from '@tanstack/react-query'
import { ClipboardList, History, Package, TriangleAlert } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Card, CardContent } from '@/components/ui/card'
import { equipmentApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime, formatMoney, formatNumber } from '@/lib/format'
import type { HistoryEvent } from '@/lib/types'

const ICONS: Record<HistoryEvent['type'], typeof ClipboardList> = {
  WORK_REQUEST: TriangleAlert,
  WORK_ORDER: ClipboardList,
  PART_CONSUMPTION: Package,
}

/**
 * Onglet Historique (EF-05) : DI, OT, pièces et coûts sur une timeline. L'API agrège déjà les
 * tables ; la timeline se remplira avec les modules Interventions (phase 3) et Stock.
 */
export function HistoryTab({ equipmentId }: { equipmentId: string }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const query = useQuery({ queryKey: ['equipment', equipmentId, 'history'], queryFn: () => equipmentApi.history(equipmentId) })

  if (query.isPending) return <p className="text-muted-foreground">{t('common.loading')}</p>
  if (query.isError) {
    return (
      <p role="alert" className="text-destructive">
        {errorMessage(query.error, t)}
      </p>
    )
  }
  const { events, totals } = query.data

  if (events.length === 0) {
    return (
      <Card>
        <CardContent className="flex flex-col items-center gap-2 py-12 text-center">
          <History className="size-10 text-muted-foreground" aria-hidden />
          <p className="font-medium">{t('equipment.history.emptyTitle')}</p>
          <p className="max-w-md text-sm text-muted-foreground">{t('equipment.history.emptyDescription')}</p>
        </CardContent>
      </Card>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <dl className="grid gap-4 sm:grid-cols-3">
        <Card>
          <CardContent className="pt-6">
            <dt className="text-xs uppercase text-muted-foreground">{t('equipment.history.workRequests')}</dt>
            <dd className="text-2xl font-semibold">{totals.workRequests}</dd>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-6">
            <dt className="text-xs uppercase text-muted-foreground">{t('equipment.history.workOrders')}</dt>
            <dd className="text-2xl font-semibold">{totals.workOrders}</dd>
          </CardContent>
        </Card>
        {totals.totalCost !== null && (
          <Card>
            <CardContent className="pt-6">
              <dt className="text-xs uppercase text-muted-foreground">{t('equipment.history.totalCost')}</dt>
              <dd className="text-2xl font-semibold">{formatMoney(totals.totalCost, lang)}</dd>
            </CardContent>
          </Card>
        )}
      </dl>
      <Card>
        <CardContent className="pt-6">
          <ol className="relative flex flex-col gap-4 border-s ps-6">
            {events.map((event) => {
              const Icon = ICONS[event.type]
              return (
                <li key={`${event.type}-${event.id}`} className="relative">
                  <span className="absolute -start-[2.05rem] flex size-6 items-center justify-center rounded-full border bg-card">
                    <Icon className="size-3.5 text-brand-navy" aria-hidden />
                  </span>
                  <p className="text-xs text-muted-foreground">
                    {formatDateTime(event.occurredAt, lang)} · {t(`equipment.history.types.${event.type}`)}
                  </p>
                  <p className="font-medium">
                    <span className="font-mono text-xs">{event.reference}</span> — {event.title}
                  </p>
                  <p className="text-sm text-muted-foreground">
                    {event.status}
                    {event.quantity !== null && <> · {formatNumber(event.quantity, lang)}</>}
                    {event.cost !== null && <> · {formatMoney(event.cost, lang)}</>}
                  </p>
                </li>
              )
            })}
          </ol>
        </CardContent>
      </Card>
    </div>
  )
}
