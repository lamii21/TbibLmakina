import { useState } from 'react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowDown, ArrowUp } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { DataTable, type DataTableColumn, type SortState } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { StatusBadge } from '@/components/StatusBadge'
import { WorkRequestStatusBadge } from '@/components/interventions/InterventionBadges'
import { SignalRequestDialog } from '@/components/interventions/SignalRequestDialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { NativeSelect } from '@/components/ui/native-select'
import { alertsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime, formatNumber } from '@/lib/format'
import { ALERT_STATUS_TONES } from '@/lib/interventions'
import { ALERT_STATUSES, type Alert, type AlertStatus } from '@/lib/types'

const PAGE_SIZE = 20
const OPEN: AlertStatus[] = ['NEW', 'ACKNOWLEDGED']

type StatusFilter = 'open' | 'all' | AlertStatus

/**
 * Alertes de seuil levées par la télémétrie (EI-15, ADR 0011) : prise en compte par le
 * responsable, DI créée depuis l'alerte (source IOT), résolution automatique au retour dans les seuils.
 */
export function AlertsPage() {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [params] = useSearchParams()
  const highlighted = params.get('open')
  const canAcknowledge = hasPermission('WORK_REQUEST_VALIDATE')
  const canCreateRequest = hasPermission('WORK_REQUEST_CREATE', 'WORK_REQUEST_VALIDATE')
  const [status, setStatus] = useState<StatusFilter>(highlighted ? 'all' : 'open')
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<SortState>({ field: 'raisedAt', dir: 'desc' })
  const [requestFor, setRequestFor] = useState<Alert | null>(null)

  const query = useQuery({
    queryKey: ['alerts', 'list', { status, page, sort }],
    queryFn: () =>
      alertsApi.search({
        status: status === 'open' ? OPEN : status === 'all' ? undefined : [status],
        page,
        size: PAGE_SIZE,
        sort: `${sort.field},${sort.dir}`,
      }),
    placeholderData: keepPreviousData,
    refetchInterval: 30_000,
  })
  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ['alerts'] })
    void queryClient.invalidateQueries({ queryKey: ['work-requests'] })
  }
  const acknowledge = useMutation({
    mutationFn: (alert: Alert) => alertsApi.acknowledge(alert.id),
    onSuccess: (alert) => {
      toast.success(t(alert.status === 'RESOLVED' ? 'alerts.acknowledgedResolved' : 'alerts.acknowledged'))
      refresh()
    },
    onError: (error) => {
      toast.error(errorMessage(error, t))
      refresh()
    },
  })

  const value = (v: number, unit: string) => <bdi dir="ltr">{formatNumber(v, lang, 1)} {unit}</bdi>
  const columns: DataTableColumn<Alert>[] = [
    {
      id: 'equipment',
      header: t('alerts.fields.equipment'),
      cell: (a) => (
        <div className="flex flex-col">
          <Link to={`/equipment/${a.equipment.id}?tab=meters`} className="font-medium underline">
            <bdi dir="ltr">{a.equipment.code}</bdi>
          </Link>
          <span className="text-xs text-muted-foreground">{a.equipment.name}</span>
        </div>
      ),
    },
    {
      id: 'measure',
      header: t('alerts.fields.measure'),
      cell: (a) => (
        <div className="flex flex-col text-sm">
          <span className="flex items-center gap-1 font-medium">
            {a.type === 'THRESHOLD_HIGH' ? (
              <ArrowUp className="size-4 text-destructive" aria-hidden />
            ) : (
              <ArrowDown className="size-4 text-destructive" aria-hidden />
            )}
            {a.meter.name}
          </span>
          <span className="text-xs text-muted-foreground">
            {t(`alerts.type.${a.type}`)} {value(a.threshold, a.meter.unit)}
          </span>
        </div>
      ),
    },
    {
      id: 'values',
      header: t('alerts.fields.values'),
      cell: (a) => (
        <div className="flex flex-col text-sm">
          <span>
            {t('alerts.peak')} : <strong>{value(a.peakValue, a.meter.unit)}</strong>
          </span>
          <span className="text-xs text-muted-foreground">
            {t('alerts.last')} : {value(a.lastValue, a.meter.unit)} · {formatDateTime(a.lastValueAt, lang)}
          </span>
        </div>
      ),
    },
    {
      id: 'status',
      header: t('alerts.fields.status'),
      sortField: 'status',
      cell: (a) => (
        <div className="flex flex-col gap-1">
          <StatusBadge tone={ALERT_STATUS_TONES[a.status]}>{t(`alerts.status.${a.status}`)}</StatusBadge>
          {a.acknowledgedBy && (
            <span className="text-xs text-muted-foreground">{t('alerts.by', { name: a.acknowledgedBy.name })}</span>
          )}
        </div>
      ),
    },
    {
      id: 'raisedAt',
      header: t('alerts.fields.raisedAt'),
      sortField: 'raisedAt',
      className: 'whitespace-nowrap text-muted-foreground',
      cell: (a) => (
        <div className="flex flex-col">
          <span>{formatDateTime(a.raisedAt, lang)}</span>
          {a.resolvedAt && (
            <span className="text-xs">{t('alerts.resolvedAt', { date: formatDateTime(a.resolvedAt, lang) })}</span>
          )}
        </div>
      ),
    },
    {
      id: 'workRequest',
      header: t('alerts.fields.workRequest'),
      cell: (a) =>
        a.workRequest ? (
          <span className="flex flex-wrap items-center gap-2">
            <Link to={`/work-requests?open=${a.workRequest.id}`} className="underline" dir="ltr">
              {a.workRequest.number}
            </Link>
            <WorkRequestStatusBadge status={a.workRequest.status} />
          </span>
        ) : (
          '—'
        ),
    },
    {
      id: 'actions',
      header: t('common.actions'),
      headerClassName: 'text-end',
      className: 'text-end',
      cell: (a) => (
        <div className="flex flex-wrap justify-end gap-2">
          {canAcknowledge && a.status === 'NEW' && (
            <Button size="sm" variant="outline" disabled={acknowledge.isPending} onClick={() => acknowledge.mutate(a)}>
              {t('alerts.acknowledge')}
            </Button>
          )}
          {canCreateRequest && !a.workRequest && (
            <Button size="sm" variant="accent" onClick={() => setRequestFor(a)}>
              {t('alerts.createRequest')}
            </Button>
          )}
        </div>
      ),
    },
  ]

  const data = query.data
  return (
    <div className="flex flex-col gap-4">
      <PageHeader title={t('alerts.title')} description={t('alerts.subtitle')} />
      <Card>
        <CardContent className="flex flex-wrap gap-3 pt-6">
          <NativeSelect
            className="max-w-[14rem]"
            aria-label={t('alerts.fields.status')}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as StatusFilter)
              setPage(0)
            }}
          >
            <option value="open">{t('alerts.filters.open')}</option>
            <option value="all">{t('alerts.filters.all')}</option>
            {ALERT_STATUSES.map((s) => (
              <option key={s} value={s}>
                {t(`alerts.status.${s}`)}
              </option>
            ))}
          </NativeSelect>
        </CardContent>
        <DataTable
          caption={t('alerts.title')}
          columns={columns}
          rows={data?.content}
          getRowId={(a) => a.id}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={status === 'open' ? t('alerts.emptyOpen') : t('alerts.empty')}
          sort={sort}
          onSortChange={(next) => {
            setSort(next)
            setPage(0)
          }}
          rowClassName={(a) =>
            a.id === highlighted ? 'bg-accent/10' : a.status === 'NEW' ? 'bg-destructive/5' : undefined
          }
          pagination={
            data && {
              page: data.page,
              totalPages: data.totalPages,
              totalElements: data.totalElements,
              onPageChange: setPage,
            }
          }
        />
      </Card>
      {requestFor && (
        <SignalRequestDialog
          title={t('alerts.createRequestTitle', { code: requestFor.equipment.code })}
          hint={t('alerts.createRequestHint')}
          onClose={() => setRequestFor(null)}
          submit={(values) => alertsApi.workRequest(requestFor.id, values)}
          onCreated={(request) => {
            toast.success(t('alerts.requestCreated', { number: request.number }))
            setRequestFor(null)
            refresh()
          }}
        />
      )}
    </div>
  )
}
