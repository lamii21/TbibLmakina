import { Suspense, lazy, useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { FileUp, Gauge, LineChart, Loader2, Plus, Radio, Settings2, Timer } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { DataTable } from '@/components/DataTable'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { meterTelemetryApi, metersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime, formatNumber, fromDateTimeLocalValue, toDateTimeLocalValue } from '@/lib/format'
import { ApiError, type FieldError } from '@/lib/http'
import type { Meter, MeterKind } from '@/lib/types'
import { parseDecimal } from '@/lib/preventive'

// Recharts n'est chargé qu'à l'ouverture d'une courbe : il reste hors du bundle principal.
const MeterChart = lazy(() => import('./MeterChart').then((m) => ({ default: m.MeterChart })))

/**
 * Onglet Compteurs (EF-06) : valeurs courantes, saisie de relevés, import CSV, historique, courbe
 * et réglages de télémétrie (mesure MQTT reliée, seuils d'alerte d'une jauge : EI-15).
 */
export function MetersTab({ equipmentId }: { equipmentId: string }) {
  const { t, i18n } = useTranslation()
  const { hasPermission } = useAuth()
  const canManage = hasPermission('EQUIPMENT_WRITE')
  const canRecord = hasPermission('METER_READING_CREATE')
  const [readingFor, setReadingFor] = useState<Meter | null>(null)
  const [creating, setCreating] = useState(false)
  const [historyOf, setHistoryOf] = useState<string | null>(null)
  const [chartOf, setChartOf] = useState<string | null>(null)
  const [telemetryFor, setTelemetryFor] = useState<Meter | null>(null)

  const metersQuery = useQuery({ queryKey: ['equipment', equipmentId, 'meters'], queryFn: () => metersApi.list(equipmentId) })
  const lang = i18n.resolvedLanguage

  return (
    <div className="flex flex-col gap-4">
      {(canManage || canRecord) && (
        <div className="flex flex-wrap justify-end gap-2">
          {canRecord && <CsvImport equipmentId={equipmentId} />}
          {canManage && (
            <Button variant="outline" onClick={() => setCreating(true)}>
              <Plus className="size-4" aria-hidden />
              {t('equipment.meters.add')}
            </Button>
          )}
        </div>
      )}

      {metersQuery.isPending && <p className="text-muted-foreground">{t('common.loading')}</p>}
      {metersQuery.isError && (
        <p role="alert" className="text-destructive">
          {errorMessage(metersQuery.error, t)}
        </p>
      )}
      {metersQuery.data?.length === 0 && (
        <Card>
          <CardContent className="pt-6 text-center text-muted-foreground">{t('equipment.meters.empty')}</CardContent>
        </Card>
      )}

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        {metersQuery.data?.map((meter) => (
          <Card key={meter.id}>
            <CardHeader className="flex-row items-start justify-between gap-2 space-y-0">
              <div>
                <CardTitle className="flex items-center gap-2 text-base">
                  {meter.kind === 'COUNTER' ? <Timer className="size-4" aria-hidden /> : <Gauge className="size-4" aria-hidden />}
                  {meter.name}
                </CardTitle>
                <p className="text-xs text-muted-foreground">{t(`equipment.meters.kinds.${meter.kind}`)}</p>
              </div>
              {canManage && (
                <Button size="sm" variant="ghost" aria-label={t('equipment.meters.telemetry.edit', { name: meter.name })}
                  title={t('equipment.meters.telemetry.title')} onClick={() => setTelemetryFor(meter)}>
                  <Settings2 className="size-4" aria-hidden />
                </Button>
              )}
            </CardHeader>
            <CardContent className="flex flex-col gap-3">
              <p className="text-3xl font-semibold text-brand-navy" dir="ltr">
                {meter.currentValue !== null ? formatNumber(meter.currentValue, lang) : '—'}{' '}
                <span className="text-base font-normal text-muted-foreground">{meter.unit}</span>
              </p>
              <p className="text-xs text-muted-foreground">
                {meter.lastReadingAt
                  ? t('equipment.meters.lastReading', { date: formatDateTime(meter.lastReadingAt, lang) })
                  : t('equipment.meters.noReading')}
              </p>
              {(meter.telemetryKey || meter.alertLow !== null || meter.alertHigh !== null) && (
                <ul className="flex flex-col gap-1 text-xs text-muted-foreground">
                  {meter.telemetryKey && (
                    <li className="flex items-center gap-1">
                      <Radio className="size-3.5" aria-hidden />
                      {t('equipment.meters.telemetry.linked')} <bdi dir="ltr" className="font-mono">{meter.telemetryKey}</bdi>
                    </li>
                  )}
                  {(meter.alertLow !== null || meter.alertHigh !== null) && (
                    <li>
                      {t('equipment.meters.telemetry.thresholds')} :{' '}
                      <bdi dir="ltr">
                        {meter.alertLow !== null ? formatNumber(meter.alertLow, lang) : '—'} …{' '}
                        {meter.alertHigh !== null ? formatNumber(meter.alertHigh, lang) : '—'} {meter.unit}
                      </bdi>
                    </li>
                  )}
                </ul>
              )}
              <div className="flex flex-wrap gap-2">
                {canRecord && (
                  <Button size="sm" variant="accent" onClick={() => setReadingFor(meter)}>
                    {t('equipment.meters.addReading')}
                  </Button>
                )}
                <Button size="sm" variant="outline" aria-expanded={historyOf === meter.id}
                  onClick={() => setHistoryOf(historyOf === meter.id ? null : meter.id)}>
                  {t('equipment.meters.history')}
                </Button>
                <Button size="sm" variant="outline" aria-expanded={chartOf === meter.id}
                  onClick={() => setChartOf(chartOf === meter.id ? null : meter.id)}>
                  <LineChart className="size-4" aria-hidden />
                  {t('equipment.meters.chart.show')}
                </Button>
              </div>
              {chartOf === meter.id && (
                <Suspense fallback={<Loader2 className="size-5 animate-spin text-muted-foreground" aria-label={t('common.loading')} />}>
                  <MeterChart meter={meter} />
                </Suspense>
              )}
              {historyOf === meter.id && <ReadingHistory meter={meter} />}
            </CardContent>
          </Card>
        ))}
      </div>

      {readingFor && (
        <ReadingDialog meter={readingFor} equipmentId={equipmentId} onClose={() => setReadingFor(null)} />
      )}
      {creating && <MeterDialog equipmentId={equipmentId} onClose={() => setCreating(false)} />}
      {telemetryFor && (
        <TelemetryDialog meter={telemetryFor} equipmentId={equipmentId} onClose={() => setTelemetryFor(null)} />
      )}
    </div>
  )
}

function ReadingHistory({ meter }: { meter: Meter }) {
  const { t, i18n } = useTranslation()
  const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: ['meter', meter.id, 'readings', page], queryFn: () => metersApi.readings(meter.id, page) })
  return (
    <div className="-mx-6 border-t">
      <DataTable
        columns={[
          { id: 'readAt', header: t('equipment.meters.readAt'), cell: (r) => formatDateTime(r.readAt, i18n.resolvedLanguage) },
          {
            id: 'value',
            header: t('equipment.meters.value'),
            className: 'text-end',
            headerClassName: 'text-end',
            cell: (r) => <span dir="ltr">{formatNumber(r.value, i18n.resolvedLanguage)} {meter.unit}</span>,
          },
          { id: 'source', header: t('equipment.meters.source'), cell: (r) => t(`equipment.meters.sources.${r.source}`) },
        ]}
        rows={query.data?.content}
        getRowId={(r) => r.id}
        loading={query.isPending}
        error={query.isError ? errorMessage(query.error, t) : null}
        emptyMessage={t('equipment.meters.noReading')}
        pagination={query.data && {
          page: query.data.page,
          totalPages: query.data.totalPages,
          totalElements: query.data.totalElements,
          onPageChange: setPage,
        }}
      />
    </div>
  )
}

function ReadingDialog({ meter, equipmentId, onClose }: { meter: Meter; equipmentId: string; onClose: () => void }) {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  const [value, setValue] = useState('')
  const [readAt, setReadAt] = useState(() => toDateTimeLocalValue(new Date()))
  const [error, setError] = useState<string | undefined>()

  const save = useMutation({
    mutationFn: () => metersApi.addReading(meter.id, Number(value.replace(',', '.')), fromDateTimeLocalValue(readAt)),
    onSuccess: () => {
      toast.success(t('equipment.meters.readingSaved'))
      void queryClient.invalidateQueries({ queryKey: ['equipment', equipmentId, 'meters'] })
      void queryClient.invalidateQueries({ queryKey: ['meter', meter.id] })
      onClose()
    },
    onError: (e) => setError(e instanceof ApiError ? `errors.${e.code}` : 'errors.network'),
  })

  const numeric = /^-?\d+([.,]\d{1,3})?$/.test(value.trim())
  // Contrôle local de confort ; la règle qui fait foi est appliquée par l'API (relevé précédent dans le temps).
  const decreasing = meter.kind === 'COUNTER' && numeric && meter.currentValue !== null
    && new Date(fromDateTimeLocalValue(readAt)) >= new Date(meter.lastReadingAt ?? 0) && Number(value.replace(',', '.')) < meter.currentValue

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('equipment.meters.readingTitle', { name: meter.name })}</DialogTitle>
          <DialogDescription>
            {meter.currentValue !== null
              ? t('equipment.meters.currentValue', { value: formatNumber(meter.currentValue, i18n.resolvedLanguage), unit: meter.unit })
              : t('equipment.meters.noReading')}
          </DialogDescription>
        </DialogHeader>
        <form
          id="reading-form"
          className="grid gap-4 sm:grid-cols-2"
          noValidate
          onSubmit={(event) => {
            event.preventDefault()
            if (numeric && !decreasing) save.mutate()
          }}
        >
          <FormField id="readingValue" label={`${t('equipment.meters.value')} (${meter.unit})`} required
            error={error ?? (value !== '' && !numeric ? 'validation.number' : decreasing ? 'errors.METER_READING_DECREASING' : undefined)}>
            <Input inputMode="decimal" dir="ltr" autoFocus value={value} onChange={(event) => {
              setValue(event.target.value)
              setError(undefined)
            }} />
          </FormField>
          <FormField id="readingDate" label={t('equipment.meters.readAt')} required>
            <Input type="datetime-local" value={readAt} max={toDateTimeLocalValue(new Date())}
              onChange={(event) => setReadAt(event.target.value)} />
          </FormField>
        </form>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            {t('common.cancel')}
          </Button>
          <Button type="submit" form="reading-form" disabled={!numeric || decreasing || save.isPending}>
            {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('common.save')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

function MeterDialog({ equipmentId, onClose }: { equipmentId: string; onClose: () => void }) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const [name, setName] = useState('')
  const [kind, setKind] = useState<MeterKind>('COUNTER')
  const [unit, setUnit] = useState('h')
  const [error, setError] = useState<string | undefined>()

  const save = useMutation({
    mutationFn: () => metersApi.create(equipmentId, { name: name.trim(), kind, unit: unit.trim() }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['equipment', equipmentId, 'meters'] })
      onClose()
    },
    onError: (e) => setError(e instanceof ApiError && e.code === 'CODE_ALREADY_USED'
      ? 'equipment.meters.nameUsed' : e instanceof ApiError ? `errors.${e.code}` : 'errors.network'),
  })
  const valid = name.trim() !== '' && unit.trim() !== ''

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('equipment.meters.add')}</DialogTitle>
          <DialogDescription>{t('equipment.meters.addHint')}</DialogDescription>
        </DialogHeader>
        <form id="meter-form" className="grid gap-4 sm:grid-cols-3" noValidate onSubmit={(event) => {
          event.preventDefault()
          if (valid) save.mutate()
        }}>
          <FormField id="meterName" label={t('equipment.meters.name')} required error={error} className="sm:col-span-3">
            <Input maxLength={100} value={name} onChange={(event) => setName(event.target.value)} />
          </FormField>
          <FormField id="meterKind" label={t('equipment.meters.kind')} className="sm:col-span-2">
            <NativeSelect value={kind} onChange={(event) => setKind(event.target.value as MeterKind)}>
              <option value="COUNTER">{t('equipment.meters.kinds.COUNTER')}</option>
              <option value="GAUGE">{t('equipment.meters.kinds.GAUGE')}</option>
            </NativeSelect>
          </FormField>
          <FormField id="meterUnit" label={t('equipment.meters.unit')} required>
            <Input maxLength={16} dir="ltr" value={unit} onChange={(event) => setUnit(event.target.value)} />
          </FormField>
        </form>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            {t('common.cancel')}
          </Button>
          <Button type="submit" form="meter-form" disabled={!valid || save.isPending}>
            {t('common.save')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

const TELEMETRY_KEY = /^[a-zA-Z][a-zA-Z0-9_]{0,31}$/

/** Réglages de télémétrie : clé MQTT reçue du simulateur ou d'un capteur, seuils d'une jauge. */
function TelemetryDialog({ meter, equipmentId, onClose }: { meter: Meter; equipmentId: string; onClose: () => void }) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const [key, setKey] = useState(meter.telemetryKey ?? '')
  const [low, setLow] = useState(meter.alertLow === null ? '' : String(meter.alertLow))
  const [high, setHigh] = useState(meter.alertHigh === null ? '' : String(meter.alertHigh))
  const [error, setError] = useState<string | undefined>()
  const gauge = meter.kind === 'GAUGE'
  const lowValue = parseDecimal(low)
  const highValue = parseDecimal(high)
  const keyError = key.trim() && !TELEMETRY_KEY.test(key.trim()) ? 'equipment.meters.telemetry.keyInvalid' : undefined
  const lowError = Number.isNaN(lowValue) ? 'validation.number' : undefined
  const highError = Number.isNaN(highValue)
    ? 'validation.number'
    : lowValue !== null && highValue !== null && !Number.isNaN(lowValue) && lowValue >= highValue
      ? 'equipment.meters.telemetry.order'
      : undefined
  const valid = !keyError && !lowError && !highError

  const save = useMutation({
    mutationFn: () =>
      meterTelemetryApi.update(meter.id, {
        telemetryKey: key.trim() || null,
        alertLow: gauge ? lowValue : null,
        alertHigh: gauge ? highValue : null,
        version: meter.version,
      }),
    onSuccess: () => {
      toast.success(t('equipment.meters.telemetry.saved'))
      void queryClient.invalidateQueries({ queryKey: ['equipment', equipmentId, 'meters'] })
      onClose()
    },
    onError: (e) => setError(e instanceof ApiError && e.code === 'CODE_ALREADY_USED'
      ? 'equipment.meters.telemetry.keyUsed' : e instanceof ApiError ? `errors.${e.code}` : 'errors.network'),
  })

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('equipment.meters.telemetry.edit', { name: meter.name })}</DialogTitle>
          <DialogDescription>{t('equipment.meters.telemetry.hint')}</DialogDescription>
        </DialogHeader>
        <form id="telemetry-form" className="grid gap-4 sm:grid-cols-2" noValidate onSubmit={(event) => {
          event.preventDefault()
          if (valid) save.mutate()
        }}>
          <FormField id="telemetryKey" label={t('equipment.meters.telemetry.key')} className="sm:col-span-2"
            hint={t('equipment.meters.telemetry.keyHint')} error={keyError ?? error}>
            <Input dir="ltr" maxLength={32} className="font-mono" value={key} onChange={(event) => {
              setKey(event.target.value)
              setError(undefined)
            }} />
          </FormField>
          {gauge && (
            <>
              <FormField id="alertLow" label={`${t('equipment.meters.telemetry.low')} (${meter.unit})`} error={lowError}>
                <Input inputMode="decimal" dir="ltr" value={low} onChange={(event) => setLow(event.target.value)} />
              </FormField>
              <FormField id="alertHigh" label={`${t('equipment.meters.telemetry.high')} (${meter.unit})`} error={highError}>
                <Input inputMode="decimal" dir="ltr" value={high} onChange={(event) => setHigh(event.target.value)} />
              </FormField>
            </>
          )}
        </form>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            {t('common.cancel')}
          </Button>
          <Button type="submit" form="telemetry-form" disabled={!valid || save.isPending}>
            {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('common.save')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

function CsvImport({ equipmentId }: { equipmentId: string }) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const input = useRef<HTMLInputElement>(null)
  const [lineErrors, setLineErrors] = useState<FieldError[] | null>(null)

  const importCsv = useMutation({
    mutationFn: (file: File) => metersApi.importCsv(file),
    onSuccess: (result) => {
      toast.success(t('equipment.meters.imported', { count: result.imported }))
      void queryClient.invalidateQueries({ queryKey: ['equipment', equipmentId, 'meters'] })
      void queryClient.invalidateQueries({ queryKey: ['meter'] })
    },
    onError: (error) => {
      if (error instanceof ApiError && error.code === 'CSV_INVALID' && error.errors.length > 0) {
        setLineErrors(error.errors)
      } else {
        toast.error(errorMessage(error, t))
      }
    },
    onSettled: () => {
      if (input.current) input.current.value = ''
    },
  })

  return (
    <>
      <input ref={input} type="file" accept=".csv,text/csv" className="sr-only" tabIndex={-1} aria-hidden
        onChange={(event) => {
          const file = event.target.files?.[0]
          if (file) importCsv.mutate(file)
        }} />
      <Button variant="outline" disabled={importCsv.isPending} onClick={() => input.current?.click()}
        title={t('equipment.meters.importHint')}>
        {importCsv.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <FileUp className="size-4" aria-hidden />}
        {t('equipment.meters.import')}
      </Button>
      <Dialog open={lineErrors !== null} onOpenChange={(open) => !open && setLineErrors(null)}>
        <DialogContent closeLabel={t('common.close')} className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>{t('equipment.meters.importFailed')}</DialogTitle>
            <DialogDescription>{t('equipment.meters.importNothing')}</DialogDescription>
          </DialogHeader>
          <ul className="max-h-80 overflow-y-auto text-sm" role="list">
            {lineErrors?.map((e, index) => (
              <li key={index} className="border-b py-2">
                <span className="font-medium">{t('equipment.meters.line', { line: e.line })}</span>{' '}
                <span className="text-muted-foreground">({e.field})</span> —{' '}
                {t(`equipment.meters.csvErrors.${e.constraint}`, {
                  defaultValue: t(`errors.${e.constraint}`, { defaultValue: t('validation.invalid') }),
                })}
              </li>
            ))}
          </ul>
          <p className="text-xs text-muted-foreground">{t('equipment.meters.importHint')}</p>
        </DialogContent>
      </Dialog>
    </>
  )
}
