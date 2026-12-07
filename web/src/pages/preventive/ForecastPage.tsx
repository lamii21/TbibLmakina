import { useMemo, useState } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { PageHeader } from '@/components/PageHeader'
import { WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { StatusBadge } from '@/components/StatusBadge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { NativeSelect } from '@/components/ui/native-select'
import { preventiveApi, sitesApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDate, intlLocale } from '@/lib/format'
import { formatMinutes } from '@/lib/interventions'
import { dayKey } from '@/lib/planning'
import { addMonths, loadLevel, monthEnd, monthGrid, monthStart } from '@/lib/preventive'
import type { ForecastItem } from '@/lib/types'
import { cn } from '@/lib/utils'

/** Trois mois affichés (horizon maximal de l'API : 92 jours). */
const MONTHS = 3

/** Charge : une seule teinte (bleu nuit), de plus en plus foncée ; le nombre reste écrit dans la case. */
const LEVEL_CLASSES = ['', 'bg-primary/10', 'bg-primary/25', 'bg-primary/45 text-primary-foreground'] as const

/**
 * Calendrier de charge préventive sur 3 mois (EF-24) : occurrences projetées des plans actifs
 * et OT préventifs déjà ouverts, avec la durée estimée cumulée par jour.
 */
export function ForecastPage() {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const today = dayKey(new Date())
  const [first, setFirst] = useState(() => monthStart(today))
  const [siteId, setSiteId] = useState('')
  const [selected, setSelected] = useState<string | null>(null)
  const from = first
  const to = monthEnd(addMonths(first, MONTHS - 1))

  const sites = useQuery({ queryKey: ['sites'], queryFn: sitesApi.list })
  const query = useQuery({
    queryKey: ['preventive', 'forecast', { from, to, siteId }],
    queryFn: () => preventiveApi.forecast(from, to, siteId || undefined),
    placeholderData: keepPreviousData,
  })

  const byDay = useMemo(() => {
    const map = new Map<string, ForecastItem[]>()
    for (const item of query.data?.items ?? []) map.set(item.date, [...(map.get(item.date) ?? []), item])
    return map
  }, [query.data])
  const totals = useMemo(() => {
    const map = new Map<string, { occurrences: number; plannedMinutes: number }>()
    for (const day of query.data?.days ?? []) map.set(day.date, day)
    return map
  }, [query.data])

  const months = Array.from({ length: MONTHS }, (_, i) => addMonths(first, i))
  const monthTitle = new Intl.DateTimeFormat(intlLocale(lang), { month: 'long', year: 'numeric', timeZone: 'UTC' })
  const weekdayFormat = new Intl.DateTimeFormat(intlLocale(lang), { weekday: 'narrow', timeZone: 'UTC' })
  // 2024-01-01 est un lundi : en-têtes de colonnes lundi → dimanche.
  const weekdays = Array.from({ length: 7 }, (_, i) => weekdayFormat.format(new Date(Date.UTC(2024, 0, 1 + i))))
  const selectedDay = selected ?? (query.data?.items.find((item) => item.date >= today)?.date ?? null)
  const selectedItems = selectedDay ? byDay.get(selectedDay) ?? [] : []
  const totalMinutes = (query.data?.days ?? []).reduce((sum, d) => sum + d.plannedMinutes, 0)

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        breadcrumbs={[{ label: t('preventive.title'), to: '/preventive' }, { label: t('preventive.forecast.title') }]}
        title={t('preventive.forecast.title')}
        description={t('preventive.forecast.subtitle')}
      />
      <Card>
        <CardContent className="flex flex-wrap items-center gap-3 pt-6">
          <Button variant="outline" size="sm" aria-label={t('preventive.forecast.previous')}
            disabled={first <= monthStart(today)} onClick={() => setFirst(addMonths(first, -1))}>
            <ChevronLeft className="size-4 rtl:rotate-180" aria-hidden />
          </Button>
          <Button variant="outline" size="sm" onClick={() => setFirst(monthStart(today))}>
            {t('preventive.forecast.today')}
          </Button>
          <Button variant="outline" size="sm" aria-label={t('preventive.forecast.next')}
            onClick={() => setFirst(addMonths(first, 1))}>
            <ChevronRight className="size-4 rtl:rotate-180" aria-hidden />
          </Button>
          <NativeSelect className="max-w-[14rem]" aria-label={t('preventive.forecast.site')} value={siteId}
            onChange={(event) => setSiteId(event.target.value)}>
            <option value="">{t('preventive.forecast.allSites')}</option>
            {sites.data?.content.map((site) => <option key={site.id} value={site.id}>{site.name}</option>)}
          </NativeSelect>
          {query.data && (
            <p className="ms-auto text-sm text-muted-foreground">
              {t('preventive.forecast.total', { count: query.data.items.length, duration: formatMinutes(totalMinutes, t) })}
            </p>
          )}
        </CardContent>
      </Card>
      {query.isError && <p role="alert" className="text-destructive">{errorMessage(query.error, t)}</p>}

      <div className="grid gap-4 xl:grid-cols-3">
        {months.map((month) => (
          <Card key={month}>
            <CardHeader className="pb-2">
              <CardTitle className="text-base capitalize">{monthTitle.format(new Date(`${month}T00:00:00Z`))}</CardTitle>
            </CardHeader>
            <CardContent>
              <table className="w-full table-fixed border-separate border-spacing-0.5 text-sm">
                <thead>
                  <tr>
                    {weekdays.map((day, i) => (
                      <th key={i} scope="col" className="pb-1 text-center text-xs font-medium text-muted-foreground">{day}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {monthGrid(month).map((week, w) => (
                    <tr key={w}>
                      {week.map((day, d) => {
                        if (!day) return <td key={d} />
                        const total = totals.get(day)
                        const items = byDay.get(day) ?? []
                        const level = total ? loadLevel(total.plannedMinutes, total.occurrences) : 0
                        const late = items.some((item) => item.overdue)
                        const label = [
                          formatDate(day, lang),
                          total ? t('preventive.forecast.dayLoad', { count: total.occurrences, duration: formatMinutes(total.plannedMinutes, t) }) : t('preventive.forecast.nothing'),
                          late ? t('preventive.forecast.late') : '',
                        ].filter(Boolean).join(' — ')
                        return (
                          <td key={d} className="p-0">
                            <button
                              type="button"
                              aria-label={label}
                              aria-pressed={selectedDay === day}
                              title={label}
                              onClick={() => setSelected(day)}
                              className={cn(
                                'relative flex h-12 w-full flex-col items-center justify-center rounded-md border border-transparent text-xs hover:border-ring',
                                LEVEL_CLASSES[level],
                                day < today && 'opacity-50',
                                day === today && 'border-accent font-bold',
                                selectedDay === day && 'ring-2 ring-ring',
                              )}
                            >
                              <span>{Number(day.slice(8))}</span>
                              {total && <span className="font-semibold">{total.occurrences}</span>}
                              {late && <span className="absolute end-1 top-1 size-1.5 rounded-full bg-destructive" aria-hidden />}
                            </button>
                          </td>
                        )
                      })}
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>
        ))}
      </div>

      <div className="flex flex-wrap items-center gap-3 text-xs text-muted-foreground" aria-hidden>
        <span>{t('preventive.forecast.legend')}</span>
        {[1, 2, 3].map((level) => (
          <span key={level} className="flex items-center gap-1">
            <span className={cn('inline-block size-4 rounded', LEVEL_CLASSES[level as 1 | 2 | 3])} />
            {t(`preventive.forecast.level${level}`)}
          </span>
        ))}
        <span className="flex items-center gap-1">
          <span className="inline-block size-2 rounded-full bg-destructive" />
          {t('preventive.forecast.late')}
        </span>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">
            {selectedDay ? t('preventive.forecast.dayTitle', { date: formatDate(selectedDay, lang) }) : t('preventive.forecast.pickDay')}
          </CardTitle>
        </CardHeader>
        <CardContent>
          {selectedDay && selectedItems.length === 0 && <p className="text-sm text-muted-foreground">{t('preventive.forecast.nothing')}</p>}
          <ul className="flex flex-col divide-y">
            {selectedItems.map((item, index) => (
              <li key={`${item.planId}-${index}`} className="flex flex-wrap items-center gap-3 py-2 text-sm">
                <Link to={`/preventive/${item.planId}`} className="font-medium underline">{item.planName}</Link>
                <span className="text-muted-foreground">
                  <bdi dir="ltr">{item.equipment.code}</bdi> — {item.equipment.name}
                </span>
                {item.reason && <span className="text-xs text-muted-foreground">{t(`preventive.reason.${item.reason}`)}</span>}
                {item.estimatedMinutes !== null && <span className="text-xs">{formatMinutes(item.estimatedMinutes, t)}</span>}
                {item.overdue && <StatusBadge tone="danger">{t('preventive.due.overdue')}</StatusBadge>}
                {item.workOrder ? (
                  <span className="ms-auto flex items-center gap-2">
                    <Link to={`/work-orders/${item.workOrder.id}`} className="underline" dir="ltr">{item.workOrder.number}</Link>
                    <WorkOrderStatusBadge status={item.workOrder.status} />
                  </span>
                ) : (
                  <span className="ms-auto text-xs text-muted-foreground">{t('preventive.forecast.projected')}</span>
                )}
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>
    </div>
  )
}
