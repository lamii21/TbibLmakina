import { useState } from 'react'
import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query'
import { Camera, OctagonX } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { DataTable, type DataTableColumn, type SortState } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { PriorityBadge, WorkRequestStatusBadge } from '@/components/interventions/InterventionBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { workRequestsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime } from '@/lib/format'
import { PRIORITIES, WORK_REQUEST_STATUSES, type Priority, type WorkRequest, type WorkRequestStatus } from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { WorkRequestDialog } from './WorkRequestDialog'

const PAGE_SIZE = 20
/** « À traiter » : nouvelles et acceptées, pas encore transformées ni rejetées. */
const TO_PROCESS: WorkRequestStatus[] = ['NEW', 'ACCEPTED']

type StatusFilter = 'todo' | 'all' | WorkRequestStatus

/**
 * Boîte de réception des demandes d'intervention (EF-11). Le responsable voit toutes les DI de
 * son périmètre ; un utilisateur qui n'a que WORK_REQUEST_READ_OWN ne voit que les siennes.
 */
export function WorkRequestsPage() {
  const { t, i18n } = useTranslation()
  const { hasPermission } = useAuth()
  const queryClient = useQueryClient()
  const [params, setParams] = useSearchParams()
  const readAll = hasPermission('WORK_REQUEST_READ_ALL')

  const [search, setSearch] = useState('')
  const q = useDebouncedValue(search.trim(), 300)
  const [status, setStatus] = useState<StatusFilter>(readAll ? 'todo' : 'all')
  const [urgency, setUrgency] = useState<Priority | ''>('')
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<SortState>({ field: 'createdAt', dir: 'desc' })
  const openId = params.get('open')

  const query = useQuery({
    queryKey: ['work-requests', 'list', { q, status, urgency, page, sort, readAll }],
    queryFn: () =>
      workRequestsApi.search({
        q,
        status: status === 'todo' ? TO_PROCESS : status === 'all' ? undefined : [status],
        urgency: urgency ? [urgency] : undefined,
        mine: !readAll,
        page,
        size: PAGE_SIZE,
        sort: `${sort.field},${sort.dir}`,
      }),
    placeholderData: keepPreviousData,
    refetchInterval: 30_000,
  })

  const open = (id: string | null) => {
    const next = new URLSearchParams(params)
    if (id) next.set('open', id)
    else next.delete('open')
    setParams(next, { replace: true })
  }

  const columns: DataTableColumn<WorkRequest>[] = [
    {
      id: 'number',
      header: t('workRequests.fields.number'),
      sortField: 'number',
      className: 'font-medium whitespace-nowrap',
      cell: (r) => (
        <button type="button" className="underline" dir="ltr" onClick={() => open(r.id)}>
          {r.number}
        </button>
      ),
    },
    {
      id: 'equipment',
      header: t('workRequests.fields.equipment'),
      cell: (r) => (
        <div className="flex flex-col">
          <span className="flex items-center gap-1 font-medium">
            {r.equipmentStopped && (
              <OctagonX className="size-4 text-destructive" aria-label={t('workRequests.machineStopped')} />
            )}
            <span dir="ltr">{r.equipment.code}</span>
          </span>
          <span className="text-xs text-muted-foreground">{r.equipment.name}</span>
        </div>
      ),
    },
    {
      id: 'description',
      header: t('workRequests.fields.description'),
      cell: (r) => (
        <span className="line-clamp-2 max-w-xs text-sm">
          {r.photoCount > 0 && <Camera className="me-1 inline size-3.5" aria-label={t('workRequests.hasPhotos')} />}
          {r.description}
        </span>
      ),
    },
    { id: 'requestedBy', header: t('workRequests.fields.requestedBy'), cell: (r) => r.requestedBy.name },
    {
      id: 'urgency',
      header: t('workRequests.fields.urgency'),
      sortField: 'urgency',
      cell: (r) => <PriorityBadge priority={r.urgency} />,
    },
    {
      id: 'status',
      header: t('workRequests.fields.status'),
      sortField: 'status',
      cell: (r) => <WorkRequestStatusBadge status={r.status} />,
    },
    {
      id: 'createdAt',
      header: t('workRequests.fields.createdAt'),
      sortField: 'createdAt',
      className: 'whitespace-nowrap text-muted-foreground',
      cell: (r) => formatDateTime(r.createdAt, i18n.resolvedLanguage),
    },
    {
      id: 'actions',
      header: t('common.actions'),
      headerClassName: 'text-end',
      className: 'text-end',
      cell: (r) => (
        <Button variant="outline" size="sm" onClick={() => open(r.id)}>
          {readAll && (r.status === 'NEW' || r.status === 'ACCEPTED') ? t('workRequests.process') : t('workRequests.view')}
        </Button>
      ),
    },
  ]

  const data = query.data

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={readAll ? t('workRequests.title') : t('workRequests.mineTitle')}
        description={readAll ? t('workRequests.subtitle') : t('workRequests.mineSubtitle')}
      />
      <Card>
        <CardContent className="flex flex-wrap gap-3 pt-6">
          <Input
            className="max-w-xs"
            type="search"
            placeholder={t('workRequests.searchPlaceholder')}
            aria-label={t('workRequests.searchPlaceholder')}
            value={search}
            onChange={(event) => {
              setSearch(event.target.value)
              setPage(0)
            }}
          />
          <NativeSelect
            className="max-w-[14rem]"
            aria-label={t('workRequests.filters.status')}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as StatusFilter)
              setPage(0)
            }}
          >
            {readAll && <option value="todo">{t('workRequests.filters.todo')}</option>}
            <option value="all">{t('workRequests.filters.allStatuses')}</option>
            {WORK_REQUEST_STATUSES.map((value) => (
              <option key={value} value={value}>
                {t(`workRequests.status.${value}`)}
              </option>
            ))}
          </NativeSelect>
          <NativeSelect
            className="max-w-[12rem]"
            aria-label={t('workRequests.filters.urgency')}
            value={urgency}
            onChange={(event) => {
              setUrgency(event.target.value as Priority | '')
              setPage(0)
            }}
          >
            <option value="">{t('workRequests.filters.allUrgencies')}</option>
            {PRIORITIES.map((value) => (
              <option key={value} value={value}>
                {t(`priority.${value}`)}
              </option>
            ))}
          </NativeSelect>
        </CardContent>
        <DataTable
          caption={t('workRequests.title')}
          columns={columns}
          rows={data?.content}
          getRowId={(r) => r.id}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={status === 'todo' ? t('workRequests.emptyTodo') : t('workRequests.empty')}
          sort={sort}
          onSortChange={(next) => {
            setSort(next)
            setPage(0)
          }}
          rowClassName={(r) => (r.equipmentStopped && r.status === 'NEW' ? 'bg-destructive/5' : undefined)}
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

      <WorkRequestDialog
        requestId={openId}
        onClose={() => open(null)}
        onChanged={(updated) => {
          toast.success(t(`workRequests.changed.${updated.status}`, { number: updated.number }))
          void queryClient.invalidateQueries({ queryKey: ['work-requests'] })
          void queryClient.invalidateQueries({ queryKey: ['work-orders'] })
          if (updated.status !== 'ACCEPTED') open(null)
        }}
      />
    </div>
  )
}
