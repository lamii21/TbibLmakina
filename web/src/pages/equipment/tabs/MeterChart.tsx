import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import {
  Area,
  CartesianGrid,
  ComposedChart,
  Line,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { Button } from '@/components/ui/button'
import { meterTelemetryApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { APP_TIME_ZONE, formatDateTime, formatNumber, intlLocale } from '@/lib/format'
import type { Meter } from '@/lib/types'

const CHART_RANGES = { '24h': 1, '7d': 7, '30d': 30 } as const
type ChartRange = keyof typeof CHART_RANGES

interface ChartPoint {
  t: number
  value: number
  band: [number, number]
  min: number
  max: number
  count: number
}

/**
 * Courbe d'un compteur (EI-15) : jauge = moyenne par pas avec la bande min-max et les seuils
 * d'alerte ; compteur cumulatif = dernière valeur du pas. Un seul axe, une seule série : le
 * titre de la carte nomme la mesure, pas de légende. Le tableau des relevés reste la vue texte.
 */
export function MeterChart({ meter }: { meter: Meter }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const [range, setRange] = useState<ChartRange>('24h')
  const query = useQuery({
    queryKey: ['meter', meter.id, 'series', range],
    queryFn: () => {
      const to = new Date()
      const from = new Date(to.getTime() - CHART_RANGES[range] * 86_400_000)
      return meterTelemetryApi.series(meter.id, from.toISOString(), to.toISOString())
    },
    refetchInterval: range === '24h' ? 60_000 : false,
  })

  const gauge = meter.kind === 'GAUGE'
  const points: ChartPoint[] = (query.data?.points ?? []).map((p) => ({
    t: new Date(p.t).getTime(),
    value: p.value,
    band: [p.min, p.max],
    min: p.min,
    max: p.max,
    count: p.count,
  }))
  const tickFormat = new Intl.DateTimeFormat(intlLocale(lang), {
    timeZone: APP_TIME_ZONE,
    ...(range === '24h' ? { hour: '2-digit', minute: '2-digit' } : { day: '2-digit', month: '2-digit' }),
  })
  // Les seuils restent visibles même si la courbe ne les atteint pas.
  const domainValues = [
    ...points.flatMap((p) => [p.min, p.max]),
    ...(gauge ? [meter.alertLow, meter.alertHigh].filter((v): v is number => v !== null) : []),
  ]
  const yMin = domainValues.length ? Math.min(...domainValues) : 0
  const yMax = domainValues.length ? Math.max(...domainValues) : 1
  const pad = (yMax - yMin) * 0.08 || 1

  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="text-sm font-medium" id={`chart-${meter.id}`}>
          {t('equipment.meters.chart.title', { name: meter.name, unit: meter.unit })}
        </p>
        <div role="group" aria-label={t('equipment.meters.chart.range')} className="flex gap-1">
          {(Object.keys(CHART_RANGES) as ChartRange[]).map((key) => (
            <Button
              key={key}
              size="sm"
              variant={range === key ? 'default' : 'outline'}
              aria-pressed={range === key}
              onClick={() => setRange(key)}
            >
              {t(`equipment.meters.chart.ranges.${key}`)}
            </Button>
          ))}
        </div>
      </div>
      {query.isError && (
        <p role="alert" className="text-sm text-destructive">
          {errorMessage(query.error, t)}
        </p>
      )}
      {query.isSuccess && points.length === 0 && (
        <p className="py-8 text-center text-sm text-muted-foreground">{t('equipment.meters.chart.empty')}</p>
      )}
      {points.length > 0 && (
        <div className="h-56 w-full" dir="ltr" role="img" aria-labelledby={`chart-${meter.id}`}>
          <ResponsiveContainer width="100%" height="100%">
            <ComposedChart data={points} margin={{ top: 8, right: 16, bottom: 0, left: 0 }}>
              <CartesianGrid vertical={false} stroke="var(--color-border)" />
              <XAxis
                dataKey="t"
                type="number"
                scale="time"
                domain={['dataMin', 'dataMax']}
                tickFormatter={(v: number) => tickFormat.format(new Date(v))}
                tick={{ fill: 'var(--color-muted-foreground)', fontSize: 12 }}
                stroke="var(--color-border)"
                minTickGap={24}
              />
              <YAxis
                domain={[yMin - pad, yMax + pad]}
                tickFormatter={(v: number) => formatNumber(v, lang, 1)}
                tick={{ fill: 'var(--color-muted-foreground)', fontSize: 12 }}
                stroke="var(--color-border)"
                width={56}
                allowDataOverflow
              />
              <Tooltip
                cursor={{ stroke: 'var(--color-muted-foreground)', strokeDasharray: '3 3' }}
                content={(props) => <ChartTooltip active={props.active} payload={props.payload} meter={meter} />}
              />
              {gauge && (
                <Area
                  dataKey="band"
                  stroke="none"
                  fill="var(--color-primary)"
                  fillOpacity={0.12}
                  isAnimationActive={false}
                  activeDot={false}
                />
              )}
              {gauge && meter.alertHigh !== null && (
                <ReferenceLine
                  y={meter.alertHigh}
                  stroke="var(--color-destructive)"
                  strokeDasharray="6 4"
                  label={{
                    value: t('equipment.meters.chart.high', { value: formatNumber(meter.alertHigh, lang) }),
                    position: 'insideTopRight',
                    fill: 'var(--color-muted-foreground)',
                    fontSize: 12,
                  }}
                />
              )}
              {gauge && meter.alertLow !== null && (
                <ReferenceLine
                  y={meter.alertLow}
                  stroke="var(--color-destructive)"
                  strokeDasharray="6 4"
                  label={{
                    value: t('equipment.meters.chart.low', { value: formatNumber(meter.alertLow, lang) }),
                    position: 'insideBottomRight',
                    fill: 'var(--color-muted-foreground)',
                    fontSize: 12,
                  }}
                />
              )}
              <Line
                dataKey="value"
                type={gauge ? 'monotone' : 'stepAfter'}
                stroke="var(--color-primary)"
                strokeWidth={2}
                dot={false}
                activeDot={{ r: 5, fill: 'var(--color-primary)', stroke: 'var(--color-card)', strokeWidth: 2 }}
                isAnimationActive={false}
              />
            </ComposedChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  )
}

function ChartTooltip({ active, payload, meter }: {
  active?: boolean
  payload?: ReadonlyArray<{ payload?: unknown }>
  meter: Meter
}) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const point = payload?.[0]?.payload as ChartPoint | undefined
  if (!active || !point) return null
  const value = (v: number) => `${formatNumber(v, lang, 1)} ${meter.unit}`
  return (
    <div className="rounded-md border bg-card px-3 py-2 text-xs shadow-md" dir={i18n.dir()}>
      <p className="font-medium">{formatDateTime(new Date(point.t).toISOString(), lang)}</p>
      <p>
        {meter.kind === 'GAUGE' ? t('equipment.meters.chart.average') : t('equipment.meters.value')} :{' '}
        <bdi dir="ltr">{value(point.value)}</bdi>
      </p>
      {meter.kind === 'GAUGE' && point.count > 1 && (
        <p className="text-muted-foreground">
          {t('equipment.meters.chart.minMax')} : <bdi dir="ltr">{value(point.min)} – {value(point.max)}</bdi>
        </p>
      )}
    </div>
  )
}
