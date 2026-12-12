import { useMemo, useState } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router-dom'
import { DataTable, type DataTableColumn } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { StatusBadge } from '@/components/StatusBadge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { NativeSelect } from '@/components/ui/native-select'
import { failureCodesApi, syncConflictsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime } from '@/lib/format'
import { NOTIFICATION_POLL_MS } from '@/lib/interventions'
import { SYNC_CONFLICT_TONES, subjectKey } from '@/lib/syncConflicts'
import type { FailureCodeRef, SyncConflict, SyncConflictStatus } from '@/lib/types'
import { ConflictPanel } from './ConflictPanel'
import { Ltr } from './Ltr'

const PAGE_SIZE = 20
type StatusFilter = 'OPEN' | 'RESOLVED' | 'ALL'

/**
 * Conflits de synchronisation à trancher par le responsable (§7.1, ADR 0015) : saisies hors ligne que
 * la fusion automatique n'a pas pu appliquer. Filtre `?workOrderId=` depuis la fiche OT, `?open=<id>` pour
 * ouvrir un conflit (cloche).
 */
export function SyncConflictsPage() {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const [params, setParams] = useSearchParams()
  const workOrderId = params.get('workOrderId') ?? undefined
  const selectedId = params.get('open')
  const [status, setStatus] = useState<StatusFilter>(selectedId ? 'ALL' : 'OPEN')
  const [page, setPage] = useState(0)

  const query = useQuery({
    queryKey: ['sync-conflicts', 'list', { status, page, workOrderId }],
    queryFn: () =>
      syncConflictsApi.search({
        status: status === 'ALL' ? undefined : (status as SyncConflictStatus),
        workOrderId,
        page,
        size: PAGE_SIZE,
      }),
    placeholderData: keepPreviousData,
    refetchInterval: NOTIFICATION_POLL_MS,
  })
  const inList = query.data?.content.find((c) => c.id === selectedId)
  const selectedQuery = useQuery({
    queryKey: ['sync-conflicts', 'detail', selectedId],
    queryFn: () => syncConflictsApi.get(selectedId!),
    enabled: !!selectedId && !inList && !query.isPending,
  })
  const selected = inList ?? selectedQuery.data
  const codesQuery = useQuery({ queryKey: ['failure-codes', 'all'], queryFn: () => failureCodesApi.list() })
  const codes = useMemo(
    () => new Map<string, FailureCodeRef>((codesQuery.data ?? []).map((c) => [c.id, c])),
    [codesQuery.data],
  )

  const setParam = (key: string, value: string | null) => {
    const next = new URLSearchParams(params)
    if (value) next.set(key, value)
    else next.delete(key)
    setParams(next, { replace: true })
  }

  const columns: DataTableColumn<SyncConflict>[] = [
    {
      id: 'createdAt',
      header: t('syncConflicts.columns.date'),
      className: 'whitespace-nowrap text-muted-foreground',
      cell: (c) => formatDateTime(c.createdAt, lang),
    },
    {
      id: 'workOrder',
      header: t('syncConflicts.columns.workOrder'),
      className: 'whitespace-nowrap',
      cell: (c) => (
        <Link to={`/work-orders/${c.workOrderId}`} className="font-medium underline">
          <Ltr>{c.workOrderNumber}</Ltr>
        </Link>
      ),
    },
    {
      id: 'equipment',
      header: t('syncConflicts.columns.equipment'),
      className: 'whitespace-nowrap',
      cell: (c) => <Ltr>{c.equipmentCode}</Ltr>,
    },
    { id: 'technician', header: t('syncConflicts.columns.technician'), cell: (c) => c.technician?.name ?? '—' },
    {
      id: 'kind',
      header: t('syncConflicts.columns.kind'),
      cell: (c) => <StatusBadge tone={SYNC_CONFLICT_TONES[c.kind]}>{t(`syncConflicts.kinds.${c.kind}`)}</StatusBadge>,
    },
    {
      id: 'subject',
      header: t('syncConflicts.columns.subject'),
      cell: (c) => (c.task ? c.task.label : t(`syncConflicts.${subjectKey(c)}`)),
    },
    {
      id: 'status',
      header: t('syncConflicts.columns.status'),
      cell: (c) =>
        c.status === 'OPEN' ? (
          <StatusBadge tone="warning">{t('syncConflicts.status.OPEN')}</StatusBadge>
        ) : (
          <StatusBadge tone="success">{t(`syncConflicts.resolutionsShort.${c.resolution}`)}</StatusBadge>
        ),
    },
    {
      id: 'actions',
      header: t('common.actions'),
      headerClassName: 'text-end',
      className: 'text-end',
      cell: (c) => (
        <Button size="sm" variant={c.status === 'OPEN' ? 'accent' : 'outline'} onClick={() => setParam('open', c.id)}>
          {c.status === 'OPEN' ? t('syncConflicts.decide') : t('syncConflicts.view')}
        </Button>
      ),
    },
  ]

  const data = query.data
  return (
    <div className="flex flex-col gap-4">
      <PageHeader title={t('syncConflicts.title')} description={t('syncConflicts.subtitle')} />
      <Card>
        <CardContent className="flex flex-wrap items-center gap-3 pt-6">
          <NativeSelect
            className="max-w-[14rem]"
            aria-label={t('syncConflicts.columns.status')}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as StatusFilter)
              setPage(0)
            }}
          >
            <option value="OPEN">{t('syncConflicts.filters.OPEN')}</option>
            <option value="RESOLVED">{t('syncConflicts.filters.RESOLVED')}</option>
            <option value="ALL">{t('syncConflicts.filters.ALL')}</option>
          </NativeSelect>
          {workOrderId && (
            <Button variant="outline" size="sm" onClick={() => setParam('workOrderId', null)}>
              {t('syncConflicts.clearWorkOrder')}
            </Button>
          )}
        </CardContent>
        <DataTable
          caption={t('syncConflicts.title')}
          columns={columns}
          rows={data?.content}
          getRowId={(c) => c.id}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={status === 'OPEN' ? t('syncConflicts.emptyOpen') : t('syncConflicts.empty')}
          rowClassName={(c) => (c.id === selectedId ? 'bg-accent/10' : undefined)}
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
      {selected && (
        <ConflictPanel key={selected.id} conflict={selected} codes={codes} onClose={() => setParam('open', null)} />
      )}
    </div>
  )
}
