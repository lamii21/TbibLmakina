import { useState } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { CalendarDays, Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { DataTable, type DataTableColumn, type SortState } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { PriorityBadge, WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { PlanDueBadge, PlanDueText } from '@/components/preventive/PlanBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { preventiveApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { intervalLabel } from '@/lib/preventive'
import { TRIGGER_TYPES, type PlanSummary, type TriggerType } from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'

const PAGE_SIZE = 20

type ActiveFilter = 'active' | 'inactive' | 'all'

/** Plans de maintenance préventive (EF-20, EF-21) : échéances, retards, OT ouvert. */
export function PreventivePlansPage() {
  const { t } = useTranslation()
  const { hasPermission } = useAuth()
  const canWrite = hasPermission('PREVENTIVE_WRITE')
  const [search, setSearch] = useState('')
  const q = useDebouncedValue(search.trim(), 300)
  const [trigger, setTrigger] = useState<TriggerType | ''>('')
  const [active, setActive] = useState<ActiveFilter>('active')
  const [overdue, setOverdue] = useState(false)
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<SortState>({ field: 'nextDueDate', dir: 'asc' })

  const query = useQuery({
    queryKey: ['preventive', 'list', { q, trigger, active, overdue, page, sort }],
    queryFn: () =>
      preventiveApi.search({
        q,
        triggerType: trigger,
        active: active === 'all' ? null : active === 'active',
        overdue: overdue || null,
        page,
        size: PAGE_SIZE,
        sort: `${sort.field},${sort.dir}`,
      }),
    placeholderData: keepPreviousData,
  })

  const columns: DataTableColumn<PlanSummary>[] = [
    {
      id: 'name',
      header: t('preventive.fields.name'),
      sortField: 'name',
      cell: (p) => (
        <div className="flex flex-col">
          <Link to={`/preventive/${p.id}`} className="font-medium underline">
            {p.name}
          </Link>
          <span className="text-xs text-muted-foreground">{t('preventive.taskCount', { count: p.taskCount })}</span>
        </div>
      ),
    },
    {
      id: 'equipment',
      header: t('preventive.fields.equipment'),
      cell: (p) => (
        <div className="flex flex-col">
          <bdi dir="ltr" className="font-medium">
            {p.equipment.code}
          </bdi>
          <span className="text-xs text-muted-foreground">{p.equipment.name}</span>
        </div>
      ),
    },
    {
      id: 'interval',
      header: t('preventive.fields.interval'),
      cell: (p) => <span className="text-sm">{intervalLabel(p, t)}</span>,
    },
    {
      id: 'nextDueDate',
      header: t('preventive.fields.nextDue'),
      sortField: 'nextDueDate',
      className: 'whitespace-nowrap',
      cell: (p) => <PlanDueText plan={p} />,
    },
    { id: 'state', header: t('preventive.fields.state'), cell: (p) => <PlanDueBadge plan={p} /> },
    {
      id: 'openWorkOrder',
      header: t('preventive.fields.openWorkOrder'),
      cell: (p) =>
        p.openWorkOrder ? (
          <span className="flex flex-wrap items-center gap-2">
            <Link to={`/work-orders/${p.openWorkOrder.id}`} className="underline" dir="ltr">
              {p.openWorkOrder.number}
            </Link>
            <WorkOrderStatusBadge status={p.openWorkOrder.status} />
          </span>
        ) : (
          '—'
        ),
    },
    { id: 'priority', header: t('preventive.fields.priority'), cell: (p) => <PriorityBadge priority={p.priority} /> },
  ]

  const data = query.data
  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('preventive.title')}
        description={t('preventive.subtitle')}
        actions={
          <>
            <Button variant="outline" asChild>
              <Link to="/preventive/forecast">
                <CalendarDays className="size-4" aria-hidden />
                {t('preventive.forecast.title')}
              </Link>
            </Button>
            {canWrite && (
              <Button variant="accent" asChild>
                <Link to="/preventive/new">
                  <Plus className="size-4" aria-hidden />
                  {t('preventive.create')}
                </Link>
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
            placeholder={t('preventive.searchPlaceholder')}
            aria-label={t('preventive.searchPlaceholder')}
            value={search}
            onChange={(event) => {
              setSearch(event.target.value)
              setPage(0)
            }}
          />
          <NativeSelect
            className="max-w-[14rem]"
            aria-label={t('preventive.fields.trigger')}
            value={trigger}
            onChange={(event) => {
              setTrigger(event.target.value as TriggerType | '')
              setPage(0)
            }}
          >
            <option value="">{t('preventive.filters.allTriggers')}</option>
            {TRIGGER_TYPES.map((value) => (
              <option key={value} value={value}>
                {t(`preventive.trigger.${value}`)}
              </option>
            ))}
          </NativeSelect>
          <NativeSelect
            className="max-w-[12rem]"
            aria-label={t('preventive.filters.activity')}
            value={active}
            onChange={(event) => {
              setActive(event.target.value as ActiveFilter)
              setPage(0)
            }}
          >
            <option value="active">{t('preventive.filters.active')}</option>
            <option value="inactive">{t('preventive.filters.inactive')}</option>
            <option value="all">{t('preventive.filters.all')}</option>
          </NativeSelect>
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              className="size-4 accent-[var(--color-accent)]"
              checked={overdue}
              onChange={(event) => {
                setOverdue(event.target.checked)
                setPage(0)
              }}
            />
            {t('preventive.filters.overdueOnly')}
          </label>
        </CardContent>
        <DataTable
          caption={t('preventive.title')}
          columns={columns}
          rows={data?.content}
          getRowId={(p) => p.id}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={t('preventive.empty')}
          sort={sort}
          onSortChange={(next) => {
            setSort(next)
            setPage(0)
          }}
          rowClassName={(p) => (p.active && p.schedule.overdue ? 'bg-destructive/5' : undefined)}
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
    </div>
  )
}
