import { useState } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { PackagePlus, Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { DataTable, type DataTableColumn, type SortState } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { StockLevelBadge } from '@/components/stock/StockBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { partsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatMoney } from '@/lib/format'
import { canSeeCosts, formatQuantity, partLocation } from '@/lib/stock'
import { PART_CATEGORIES, type Part, type PartCategory } from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { PartFormDialog } from './PartFormDialog'

const PAGE_SIZE = 20

/** Catalogue des pièces détachées (EF-30) : stock physique, réservé et disponible, seuil, emplacement. */
export function PartsPage() {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const { hasPermission } = useAuth()
  const canWrite = hasPermission('STOCK_WRITE')
  const costs = canSeeCosts(hasPermission)
  const [search, setSearch] = useState('')
  const q = useDebouncedValue(search.trim(), 300)
  const [category, setCategory] = useState<PartCategory | ''>('')
  const [warehouse, setWarehouse] = useState('')
  const [belowMinimum, setBelowMinimum] = useState(false)
  const [page, setPage] = useState(0)
  const [sort, setSort] = useState<SortState>({ field: 'reference', dir: 'asc' })
  const [creating, setCreating] = useState(false)

  const warehouses = useQuery({ queryKey: ['parts', 'warehouses'], queryFn: partsApi.warehouses })
  const query = useQuery({
    queryKey: ['parts', 'list', { q, category, warehouse, belowMinimum, page, sort }],
    queryFn: () =>
      partsApi.search({
        q,
        category,
        warehouse,
        belowMinimum: belowMinimum || null,
        page,
        size: PAGE_SIZE,
        sort: `${sort.field},${sort.dir}`,
      }),
    placeholderData: keepPreviousData,
  })

  const resetPage = () => setPage(0)
  const columns: DataTableColumn<Part>[] = [
    {
      id: 'reference',
      header: t('stock.fields.reference'),
      sortField: 'reference',
      cell: (p) => (
        <div className="flex flex-col">
          <Link to={`/stock/parts/${p.id}`} className="font-medium underline">
            <bdi dir="ltr">{p.reference}</bdi>
          </Link>
          <span className="text-xs text-muted-foreground">{p.name}</span>
        </div>
      ),
    },
    {
      id: 'category',
      header: t('stock.fields.category'),
      sortField: 'category',
      cell: (p) => t(`stock.category.${p.category}`),
    },
    {
      id: 'location',
      header: t('stock.fields.location'),
      sortField: 'warehouse',
      cell: (p) => <bdi dir="ltr" className="whitespace-nowrap text-sm">{partLocation(p)}</bdi>,
    },
    {
      id: 'available',
      header: t('stock.fields.available'),
      className: 'whitespace-nowrap',
      cell: (p) => (
        <div className="flex flex-col">
          <span className="font-medium">{formatQuantity(p.quantityAvailable, p.unit, lang)}</span>
          {p.quantityReserved > 0 && (
            <span className="text-xs text-muted-foreground">
              {t('stock.reservedOf', {
                reserved: formatQuantity(p.quantityReserved, p.unit, lang),
                onHand: formatQuantity(p.quantityOnHand, p.unit, lang),
              })}
            </span>
          )}
        </div>
      ),
    },
    {
      id: 'minStock',
      header: t('stock.fields.minStock'),
      className: 'whitespace-nowrap',
      cell: (p) => formatQuantity(p.minStock, p.unit, lang),
    },
    { id: 'level', header: t('stock.fields.level'), cell: (p) => <StockLevelBadge part={p} /> },
    ...(costs
      ? [
          {
            id: 'averageUnitCost',
            header: t('stock.fields.averageUnitCost'),
            sortField: 'averageUnitCost',
            className: 'whitespace-nowrap text-end',
            headerClassName: 'text-end',
            cell: (p: Part) => formatMoney(p.averageUnitCost, lang),
          },
        ]
      : []),
    { id: 'abc', header: t('stock.fields.abcClass'), sortField: 'abcClass', cell: (p) => p.abcClass ?? '—' },
  ]

  const data = query.data
  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('stock.parts.title')}
        description={t('stock.parts.subtitle')}
        actions={
          canWrite && (
            <>
              <Button variant="outline" asChild>
                <Link to="/stock/receipts">
                  <PackagePlus className="size-4" aria-hidden />
                  {t('stock.receipts.title')}
                </Link>
              </Button>
              <Button variant="accent" onClick={() => setCreating(true)}>
                <Plus className="size-4" aria-hidden />
                {t('stock.parts.create')}
              </Button>
            </>
          )
        }
      />
      <Card>
        <CardContent className="flex flex-wrap items-center gap-3 pt-6">
          <Input
            className="max-w-xs"
            type="search"
            placeholder={t('stock.parts.searchPlaceholder')}
            aria-label={t('stock.parts.searchPlaceholder')}
            value={search}
            onChange={(event) => {
              setSearch(event.target.value)
              resetPage()
            }}
          />
          <NativeSelect
            className="max-w-[14rem]"
            aria-label={t('stock.fields.category')}
            value={category}
            onChange={(event) => {
              setCategory(event.target.value as PartCategory | '')
              resetPage()
            }}
          >
            <option value="">{t('stock.parts.allCategories')}</option>
            {PART_CATEGORIES.map((value) => (
              <option key={value} value={value}>
                {t(`stock.category.${value}`)}
              </option>
            ))}
          </NativeSelect>
          <NativeSelect
            className="max-w-[12rem]"
            aria-label={t('stock.fields.warehouse')}
            value={warehouse}
            onChange={(event) => {
              setWarehouse(event.target.value)
              resetPage()
            }}
          >
            <option value="">{t('stock.parts.allWarehouses')}</option>
            {(warehouses.data ?? []).map((value) => (
              <option key={value} value={value}>
                {value}
              </option>
            ))}
          </NativeSelect>
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              className="size-4 accent-[var(--color-accent)]"
              checked={belowMinimum}
              onChange={(event) => {
                setBelowMinimum(event.target.checked)
                resetPage()
              }}
            />
            {t('stock.parts.belowMinimumOnly')}
          </label>
        </CardContent>
        <DataTable
          caption={t('stock.parts.title')}
          columns={columns}
          rows={data?.content}
          getRowId={(p) => p.id}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={t('stock.parts.empty')}
          sort={sort}
          onSortChange={(next) => {
            setSort(next)
            resetPage()
          }}
          rowClassName={(p) => (p.belowMinimum ? 'bg-destructive/5' : undefined)}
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
      {creating && <PartFormDialog part={null} onClose={() => setCreating(false)} />}
    </div>
  )
}
