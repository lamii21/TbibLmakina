import { useState } from 'react'
import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query'
import { Archive, Columns3, List, Lock, Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { DataTable, type DataTableColumn, type SortState } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { PriorityBadge, WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { useTransitionFlow } from '@/components/interventions/useTransitionFlow'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { techniciansApi, workOrdersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime } from '@/lib/format'
import { KANBAN_SHOW_FINISHED_KEY, readBooleanPreference, writeBooleanPreference } from '@/lib/preferences'
import {
  PRIORITIES,
  WORK_ORDER_STATUSES,
  WORK_ORDER_TYPES,
  type Priority,
  type WorkOrderStatus,
  type WorkOrderSummary,
  type WorkOrderType,
} from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { WorkOrderFormDialog } from './WorkOrderFormDialog'
import { WorkOrderKanban } from './WorkOrderKanban'

const PAGE_SIZE = 20
/** Le Kanban charge au plus 100 OT (taille maximale d'une page de l'API). */
const KANBAN_SIZE = 100
/** Clôturés et annulés : masqués par défaut, les 5 colonnes actives tiennent sur un écran de 1440 px. */
const FINISHED_STATUSES: readonly WorkOrderStatus[] = ['CLOSED', 'CANCELLED']
const ACTIVE_COLUMNS = WORK_ORDER_STATUSES.filter((s) => !FINISHED_STATUSES.includes(s))

/** Ordres de travail (EF-12 à EF-14) : liste filtrable ou Kanban, selon le paramètre ?view=. */
export function WorkOrdersPage() {
  const { t, i18n } = useTranslation()
  const { hasPermission } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [params, setParams] = useSearchParams()
  const view = params.get('view') === 'list' ? 'list' : 'kanban'
  const readAll = hasPermission('WORK_ORDER_READ_ALL')

  const [search, setSearch] = useState('')
  const q = useDebouncedValue(search.trim(), 300)
  const [status, setStatus] = useState<WorkOrderStatus | ''>('')
  const [priority, setPriority] = useState<Priority | ''>('')
  const [type, setType] = useState<WorkOrderType | ''>('')
  const [technicianId, setTechnicianId] = useState('')
  const [showFinished, setShowFinished] = useState(() => readBooleanPreference(KANBAN_SHOW_FINISHED_KEY, false))
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<SortState>({ field: 'createdAt', dir: 'desc' })
  const [createOpen, setCreateOpen] = useState(false)
  const [createKey, setCreateKey] = useState(0)
  const flow = useTransitionFlow()

  const technicians = useQuery({ queryKey: ['technicians'], queryFn: techniciansApi.list, enabled: readAll })
  const common = {
    q,
    priority: priority ? [priority] : undefined,
    type: type ? [type] : undefined,
    technicianId: technicianId || undefined,
  }
  const listQuery = useQuery({
    queryKey: ['work-orders', 'list', { ...common, status, page, sort }],
    queryFn: () =>
      workOrdersApi.search({ ...common, status: status ? [status] : undefined, page, size: PAGE_SIZE, sort: `${sort.field},${sort.dir}` }),
    placeholderData: keepPreviousData,
    enabled: view === 'list',
  })
  const kanbanColumns = showFinished ? WORK_ORDER_STATUSES : ACTIVE_COLUMNS
  const kanbanQuery = useQuery({
    queryKey: ['work-orders', 'kanban', { ...common, showFinished }],
    queryFn: () =>
      workOrdersApi.search({ ...common, status: [...kanbanColumns], page: 0, size: KANBAN_SIZE, sort: 'updatedAt,desc' }),
    placeholderData: keepPreviousData,
    enabled: view === 'kanban',
    refetchInterval: 30_000,
  })

  const setView = (next: 'list' | 'kanban') => {
    const nextParams = new URLSearchParams(params)
    nextParams.set('view', next)
    setParams(nextParams, { replace: true })
  }
  const resetPage = () => setPage(0)
  const toggleFinished = () => {
    const next = !showFinished
    setShowFinished(next)
    writeBooleanPreference(KANBAN_SHOW_FINISHED_KEY, next)
  }

  const columns: DataTableColumn<WorkOrderSummary>[] = [
    {
      id: 'number',
      header: t('workOrders.fields.number'),
      sortField: 'number',
      className: 'whitespace-nowrap font-medium',
      cell: (o) => <Link to={`/work-orders/${o.id}`} className="underline" dir="ltr">{o.number}</Link>,
    },
    {
      id: 'title',
      header: t('workOrders.fields.title'),
      sortField: 'title',
      cell: (o) => (
        <div className="flex flex-col">
          <span className="font-medium">{o.title}</span>
          <span className="flex items-center gap-1 text-xs text-muted-foreground">
            <span dir="ltr">{o.equipment.code}</span> · {o.equipment.name}
            {o.lotoRequired && !o.lotoCompleted && <Lock className="size-3 text-brand-orange" aria-label={t('workOrders.lockout.required')} />}
          </span>
        </div>
      ),
    },
    { id: 'type', header: t('workOrders.fields.type'), cell: (o) => t(`workOrders.type.${o.type}`) },
    { id: 'priority', header: t('workOrders.fields.priority'), sortField: 'priority', cell: (o) => <PriorityBadge priority={o.priority} /> },
    { id: 'status', header: t('workOrders.fields.status'), sortField: 'status', cell: (o) => <WorkOrderStatusBadge status={o.status} /> },
    {
      id: 'assignees',
      header: t('workOrders.fields.technicians'),
      cell: (o) => o.assignees.map((a) => a.name).join(', ') || <span className="text-muted-foreground">{t('workOrders.unassigned')}</span>,
    },
    {
      id: 'plannedStart',
      header: t('workOrders.fields.plannedStart'),
      sortField: 'plannedStart',
      className: 'whitespace-nowrap text-muted-foreground',
      cell: (o) => formatDateTime(o.plannedStart, i18n.resolvedLanguage) || t('workOrders.unscheduled'),
    },
  ]

  const kanban = kanbanQuery.data

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('workOrders.title')}
        description={readAll ? t('workOrders.subtitle') : t('workOrders.mineSubtitle')}
        actions={
          <>
            <div role="group" aria-label={t('workOrders.view.label')} className="flex rounded-md border bg-card p-0.5">
              <Button size="sm" variant={view === 'kanban' ? 'default' : 'ghost'} aria-pressed={view === 'kanban'} onClick={() => setView('kanban')}>
                <Columns3 className="size-4" aria-hidden />
                {t('workOrders.view.kanban')}
              </Button>
              <Button size="sm" variant={view === 'list' ? 'default' : 'ghost'} aria-pressed={view === 'list'} onClick={() => setView('list')}>
                <List className="size-4" aria-hidden />
                {t('workOrders.view.list')}
              </Button>
            </div>
            {hasPermission('WORK_ORDER_CREATE') && (
              <Button variant="accent" onClick={() => { setCreateKey((k) => k + 1); setCreateOpen(true) }}>
                <Plus className="size-4" aria-hidden />
                {t('workOrders.create')}
              </Button>
            )}
          </>
        }
      />

      <Card>
        <CardContent className="flex flex-wrap items-center gap-3 pt-6">
          <Input
            className="max-w-xs"
            type="search"
            placeholder={t('workOrders.searchPlaceholder')}
            aria-label={t('workOrders.searchPlaceholder')}
            value={search}
            onChange={(e) => { setSearch(e.target.value); resetPage() }}
          />
          {view === 'list' && (
            <NativeSelect className="max-w-[12rem]" aria-label={t('workOrders.filters.status')} value={status}
              onChange={(e) => { setStatus(e.target.value as WorkOrderStatus | ''); resetPage() }}>
              <option value="">{t('workOrders.filters.allStatuses')}</option>
              {WORK_ORDER_STATUSES.map((value) => <option key={value} value={value}>{t(`workOrders.status.${value}`)}</option>)}
            </NativeSelect>
          )}
          <NativeSelect className="max-w-[12rem]" aria-label={t('workOrders.filters.priority')} value={priority}
            onChange={(e) => { setPriority(e.target.value as Priority | ''); resetPage() }}>
            <option value="">{t('workOrders.filters.allPriorities')}</option>
            {PRIORITIES.map((value) => <option key={value} value={value}>{t(`priority.${value}`)}</option>)}
          </NativeSelect>
          <NativeSelect className="max-w-[12rem]" aria-label={t('workOrders.filters.type')} value={type}
            onChange={(e) => { setType(e.target.value as WorkOrderType | ''); resetPage() }}>
            <option value="">{t('workOrders.filters.allTypes')}</option>
            {WORK_ORDER_TYPES.map((value) => <option key={value} value={value}>{t(`workOrders.type.${value}`)}</option>)}
          </NativeSelect>
          {readAll && (
            <NativeSelect className="max-w-[14rem]" aria-label={t('workOrders.filters.technician')} value={technicianId}
              onChange={(e) => { setTechnicianId(e.target.value); resetPage() }}>
              <option value="">{t('workOrders.filters.allTechnicians')}</option>
              {(technicians.data ?? []).map((tech) => <option key={tech.id} value={tech.id}>{tech.name}</option>)}
            </NativeSelect>
          )}
          {view === 'kanban' && (
            <Button variant={showFinished ? 'default' : 'outline'} aria-pressed={showFinished} onClick={toggleFinished}>
              <Archive className="size-4" aria-hidden />
              {t('workOrders.filters.showFinished')}
            </Button>
          )}
        </CardContent>

        {view === 'list' && (
          <DataTable
            caption={t('workOrders.title')}
            columns={columns}
            rows={listQuery.data?.content}
            getRowId={(o) => o.id}
            loading={listQuery.isPending}
            error={listQuery.isError ? errorMessage(listQuery.error, t) : null}
            emptyMessage={t('workOrders.empty')}
            sort={sort}
            onSortChange={(next) => { setSort(next); resetPage() }}
            pagination={listQuery.data && {
              page: listQuery.data.page,
              totalPages: listQuery.data.totalPages,
              totalElements: listQuery.data.totalElements,
              onPageChange: setPage,
            }}
          />
        )}
      </Card>

      {view === 'kanban' && (
        <div className="flex flex-col gap-2">
          {kanbanQuery.isError && <p role="alert" className="text-destructive">{errorMessage(kanbanQuery.error, t)}</p>}
          {kanbanQuery.isPending && <p className="text-muted-foreground">{t('common.loading')}</p>}
          {kanban && kanban.totalElements > kanban.content.length && (
            <p className="text-sm text-muted-foreground">
              {t('workOrders.kanban.truncated', { shown: kanban.content.length, total: kanban.totalElements })}
            </p>
          )}
          {kanban && (
            <>
              <p className="text-sm text-muted-foreground">{t('workOrders.kanban.hint')}</p>
              <WorkOrderKanban columns={kanbanColumns} orders={kanban.content} onMove={flow.request} />
            </>
          )}
        </div>
      )}

      {flow.dialog}
      <WorkOrderFormDialog
        key={createKey}
        open={createOpen}
        onOpenChange={setCreateOpen}
        onCreated={(detail) => {
          setCreateOpen(false)
          toast.success(t('workOrders.created', { number: detail.summary.number }))
          void queryClient.invalidateQueries({ queryKey: ['work-orders'] })
          navigate(`/work-orders/${detail.summary.id}`)
        }}
      />
    </div>
  )
}
