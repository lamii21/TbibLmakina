import { useMemo, useState } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Building2, Cog, Factory, Plus, Printer, Rows3, X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { DataTable, type DataTableColumn, type SortState } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { TreeView, type TreeNodeData } from '@/components/TreeView'
import { CriticalityBadge, EquipmentStatusBadge } from '@/components/equipment/EquipmentStatusBadge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { areasApi, equipmentApi, sitesApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { EQUIPMENT_STATUS_TONE } from '@/lib/equipmentStatus'
import {
  CRITICALITIES,
  EQUIPMENT_STATUSES,
  type Criticality,
  type Equipment,
  type EquipmentStatus,
  type EquipmentTreeNode,
} from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { cn } from '@/lib/utils'
import { PrintLabelsDialog } from './PrintLabelsDialog'

const PAGE_SIZE = 20

const TREE_ICONS = {
  SITE: Building2,
  WORKSHOP: Factory,
  LINE: Rows3,
  EQUIPMENT: Cog,
} as const

const DOT_CLASS = {
  success: 'bg-success',
  danger: 'bg-destructive',
  warning: 'bg-brand-orange',
  neutral: 'bg-muted-foreground',
  info: 'bg-primary',
} as const

function toTreeData(nodes: EquipmentTreeNode[], statusLabel: (s: EquipmentStatus) => string): TreeNodeData[] {
  return nodes.map((node) => {
    const Icon = TREE_ICONS[node.type]
    const tone = node.status ? EQUIPMENT_STATUS_TONE[node.status] : null
    return {
      id: node.id,
      textValue: `${node.code} — ${node.name}`,
      label: (
        <>
          <span className="font-mono text-xs text-muted-foreground">{node.code}</span> {node.name}
        </>
      ),
      icon: <Icon className="size-4 shrink-0 text-muted-foreground" aria-hidden />,
      trailing:
        node.status && tone ? (
          <span className={cn('size-2.5 shrink-0 rounded-full', DOT_CLASS[tone])} title={statusLabel(node.status)}>
            <span className="sr-only">{statusLabel(node.status)}</span>
          </span>
        ) : undefined,
      children: toTreeData(node.children, statusLabel),
    }
  })
}

function indexTree(nodes: EquipmentTreeNode[], parentSiteId: string | null, index = new Map<string, { node: EquipmentTreeNode; siteId: string }>()) {
  for (const node of nodes) {
    const siteId = node.type === 'SITE' ? node.id : parentSiteId!
    index.set(node.id, { node, siteId })
    indexTree(node.children, siteId, index)
  }
  return index
}

/** Module Équipements : arborescence (EF-01) à gauche, liste filtrable à droite. */
export function EquipmentListPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { hasPermission } = useAuth()
  const canWrite = hasPermission('EQUIPMENT_WRITE')

  const [siteId, setSiteId] = useState('')
  const [areaId, setAreaId] = useState('')
  const [criticality, setCriticality] = useState<Criticality | ''>('')
  const [status, setStatus] = useState<EquipmentStatus | ''>('')
  const [search, setSearch] = useState('')
  const q = useDebouncedValue(search.trim(), 300)
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<SortState>({ field: 'code', dir: 'asc' })
  const [selected, setSelected] = useState<Set<string>>(new Set())
  const [printOpen, setPrintOpen] = useState(false)

  const treeQuery = useQuery({ queryKey: ['equipment-tree'], queryFn: () => equipmentApi.tree() })
  const sitesQuery = useQuery({ queryKey: ['sites', 'all'], queryFn: sitesApi.list, staleTime: 60_000 })
  const areasQuery = useQuery({
    queryKey: ['areas', siteId],
    queryFn: () => areasApi.list(siteId),
    enabled: siteId !== '',
    staleTime: 60_000,
  })
  const listQuery = useQuery({
    queryKey: ['equipment', { siteId, areaId, criticality, status, q, page, sort }],
    queryFn: () =>
      equipmentApi.search({ siteId, areaId, criticality, status, q, page, size: PAGE_SIZE, sort: `${sort.field},${sort.dir}` }),
    placeholderData: keepPreviousData,
  })

  const statusLabel = (s: EquipmentStatus) => t(`equipment.status.${s}`)
  const treeData = useMemo(() => toTreeData(treeQuery.data ?? [], statusLabel),
    // eslint-disable-next-line react-hooks/exhaustive-deps -- le libellé dépend seulement de la langue
    [treeQuery.data, t])
  const treeIndex = useMemo(() => indexTree(treeQuery.data ?? [], null), [treeQuery.data])
  const defaultExpanded = useMemo(
    () => (treeQuery.data ?? []).flatMap((site) => [site.id, ...site.children.map((w) => w.id)]),
    [treeQuery.data],
  )

  const resetPage = () => setPage(0)

  const onTreeSelect = (id: string) => {
    const entry = treeIndex.get(id)
    if (!entry) return
    if (entry.node.type === 'EQUIPMENT') {
      navigate(`/equipment/${id}`)
      return
    }
    setSiteId(entry.siteId)
    setAreaId(entry.node.type === 'SITE' ? '' : id)
    resetPage()
  }

  const clearFilters = () => {
    setSiteId('')
    setAreaId('')
    setCriticality('')
    setStatus('')
    setSearch('')
    resetPage()
  }
  const hasFilters = siteId !== '' || areaId !== '' || criticality !== '' || status !== '' || search !== ''

  const columns: DataTableColumn<Equipment>[] = [
    {
      id: 'code',
      header: t('equipment.fields.code'),
      sortField: 'code',
      className: 'font-mono text-xs whitespace-nowrap',
      cell: (e) => e.code,
    },
    {
      id: 'name',
      header: t('equipment.fields.name'),
      sortField: 'name',
      cell: (e) => (
        <Link to={`/equipment/${e.id}`} className="font-medium text-brand-navy hover:underline">
          {e.name}
        </Link>
      ),
    },
    { id: 'family', header: t('equipment.fields.family'), cell: (e) => t(`equipment.family.${e.family}`) },
    {
      id: 'location',
      header: t('equipment.fields.location'),
      cell: (e) => (
        <span className="text-muted-foreground">
          {e.site.code} · {e.area.name}
          {e.parent && <> · {e.parent.code}</>}
        </span>
      ),
    },
    {
      id: 'criticality',
      header: t('equipment.fields.criticality'),
      sortField: 'criticality',
      cell: (e) => <CriticalityBadge criticality={e.criticality} />,
    },
    {
      id: 'status',
      header: t('equipment.fields.status'),
      sortField: 'status',
      cell: (e) => <EquipmentStatusBadge status={e.status} />,
    },
  ]

  const data = listQuery.data

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('equipment.title')}
        description={t('equipment.subtitle')}
        actions={
          canWrite && (
            <>
              <Button variant="outline" disabled={selected.size === 0} onClick={() => setPrintOpen(true)}>
                <Printer className="size-4" aria-hidden />
                {t('equipment.labels.printSelection', { count: selected.size })}
              </Button>
              <Button variant="accent" asChild>
                <Link to="/equipment/new">
                  <Plus className="size-4" aria-hidden />
                  {t('equipment.create')}
                </Link>
              </Button>
            </>
          )
        }
      />

      <div className="grid gap-4 lg:grid-cols-[minmax(16rem,22rem)_1fr]">
        <Card className="h-fit lg:sticky lg:top-4">
          <CardHeader className="pb-2">
            <CardTitle className="text-base">{t('equipment.tree.title')}</CardTitle>
          </CardHeader>
          <CardContent className="max-h-[70vh] overflow-y-auto">
            {treeQuery.isPending && <p className="text-sm text-muted-foreground">{t('common.loading')}</p>}
            {treeQuery.isError && (
              <p role="alert" className="text-sm text-destructive">
                {errorMessage(treeQuery.error, t)}
              </p>
            )}
            {treeQuery.data?.length === 0 && <p className="text-sm text-muted-foreground">{t('equipment.tree.empty')}</p>}
            {treeData.length > 0 && (
              <TreeView
                key={defaultExpanded.join(',')}
                nodes={treeData}
                label={t('equipment.tree.title')}
                selectedId={areaId || siteId || null}
                onSelect={onTreeSelect}
                defaultExpandedIds={defaultExpanded}
              />
            )}
          </CardContent>
        </Card>

        <Card className="min-w-0">
          <CardContent className="flex flex-wrap items-center gap-3 pt-6">
            <Input
              className="max-w-xs"
              type="search"
              placeholder={t('equipment.searchPlaceholder')}
              aria-label={t('equipment.searchPlaceholder')}
              value={search}
              onChange={(event) => {
                setSearch(event.target.value)
                resetPage()
              }}
            />
            <NativeSelect
              className="max-w-[12rem]"
              aria-label={t('equipment.filters.site')}
              value={siteId}
              onChange={(event) => {
                setSiteId(event.target.value)
                setAreaId('')
                resetPage()
              }}
            >
              <option value="">{t('equipment.filters.allSites')}</option>
              {(sitesQuery.data?.content ?? []).map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </NativeSelect>
            <NativeSelect
              className="max-w-[14rem]"
              aria-label={t('equipment.filters.area')}
              value={areaId}
              disabled={siteId === ''}
              onChange={(event) => {
                setAreaId(event.target.value)
                resetPage()
              }}
            >
              <option value="">{t('equipment.filters.allAreas')}</option>
              {(areasQuery.data?.content ?? []).map((a) => (
                <option key={a.id} value={a.id}>
                  {a.parent ? `${a.parent.code} › ${a.name}` : a.name}
                </option>
              ))}
            </NativeSelect>
            <NativeSelect
              className="max-w-[11rem]"
              aria-label={t('equipment.filters.criticality')}
              value={criticality}
              onChange={(event) => {
                setCriticality(event.target.value as Criticality | '')
                resetPage()
              }}
            >
              <option value="">{t('equipment.filters.allCriticalities')}</option>
              {CRITICALITIES.map((c) => (
                <option key={c} value={c}>
                  {c} — {t(`equipment.criticality.${c}`)}
                </option>
              ))}
            </NativeSelect>
            <NativeSelect
              className="max-w-[12rem]"
              aria-label={t('equipment.filters.status')}
              value={status}
              onChange={(event) => {
                setStatus(event.target.value as EquipmentStatus | '')
                resetPage()
              }}
            >
              <option value="">{t('equipment.filters.allStatuses')}</option>
              {EQUIPMENT_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {t(`equipment.status.${s}`)}
                </option>
              ))}
            </NativeSelect>
            {hasFilters && (
              <Button variant="ghost" size="sm" onClick={clearFilters}>
                <X className="size-4" aria-hidden />
                {t('equipment.filters.clear')}
              </Button>
            )}
          </CardContent>

          <DataTable
            caption={t('equipment.title')}
            columns={columns}
            rows={data?.content}
            getRowId={(e) => e.id}
            loading={listQuery.isPending}
            error={listQuery.isError ? errorMessage(listQuery.error, t) : null}
            emptyMessage={t('equipment.empty')}
            sort={sort}
            onSortChange={(next) => {
              setSort(next)
              resetPage()
            }}
            pagination={
              data && {
                page: data.page,
                totalPages: data.totalPages,
                totalElements: data.totalElements,
                onPageChange: setPage,
              }
            }
            selection={
              canWrite
                ? { selected, onChange: setSelected, rowLabel: (e) => `${e.code} ${e.name}` }
                : undefined
            }
          />
        </Card>
      </div>

      <PrintLabelsDialog
        key={printOpen ? 'open' : 'closed'}
        open={printOpen}
        equipmentIds={[...selected]}
        onOpenChange={setPrintOpen}
      />
    </div>
  )
}
