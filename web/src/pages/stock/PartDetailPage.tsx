import { useState } from 'react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { ClipboardCheck, FileText, PackagePlus, Pencil } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { DataTable } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { MovementTypeBadge, PurchaseRequestStatusBadge, StockLevelBadge } from '@/components/stock/StockBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { partsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDate, formatDateTime, formatMoney } from '@/lib/format'
import { canSeeCosts, formatQuantity, leadTimeSourceLabel, partLocation, reorderFormulas, signedQuantity } from '@/lib/stock'
import type { Part, StockMovement } from '@/lib/types'
import { InventoryDialog } from './InventoryDialog'
import { PartFormDialog } from './PartFormDialog'
import { PurchaseRequestDialog } from './PurchaseRequestDialog'

const TABS = ['movements', 'reorder', 'suppliers', 'equipment', 'reservations'] as const
type TabId = (typeof TABS)[number]

/** Fiche pièce (EF-30, EF-31, EI-14) : stock physique / réservé / disponible, journal, point de commande. */
export function PartDetailPage() {
  const { id } = useParams() as { id: string }
  const { t } = useTranslation()
  const { hasPermission } = useAuth()
  const costs = canSeeCosts(hasPermission)
  const canWrite = hasPermission('STOCK_WRITE')
  const canValidate = hasPermission('STOCK_VALIDATE')
  const canSeeReservations = hasPermission('WORK_ORDER_READ_ALL')
  const visibleTabs = TABS.filter((tab) => tab !== 'reservations' || canSeeReservations)
  const [searchParams, setSearchParams] = useSearchParams()
  const requested = searchParams.get('tab')
  const tab: TabId = (visibleTabs as readonly string[]).includes(requested ?? '') ? (requested as TabId) : 'movements'
  const [dialog, setDialog] = useState<'edit' | 'inventory' | 'purchase' | null>(null)

  const query = useQuery({ queryKey: ['parts', 'detail', id], queryFn: () => partsApi.get(id) })

  if (query.isPending) return <p className="text-muted-foreground">{t('common.loading')}</p>
  if (query.isError) {
    return (
      <div className="flex flex-col gap-3">
        <p role="alert" className="text-destructive">{errorMessage(query.error, t)}</p>
        <Link to="/stock" className="text-sm underline">{t('stock.parts.backToList')}</Link>
      </div>
    )
  }
  const part = query.data

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={part.name}
        titleAddon={<StockLevelBadge part={part} />}
        description={
          <span>
            <bdi dir="ltr" className="font-mono">{part.reference}</bdi> · {t(`stock.category.${part.category}`)} ·{' '}
            <bdi dir="ltr">{partLocation(part)}</bdi>
          </span>
        }
        breadcrumbs={[{ label: t('stock.parts.title'), to: '/stock' }, { label: part.reference }]}
        actions={
          <>
            {canWrite && (
              <Button variant="outline" asChild>
                <Link to={`/stock/receipts?reference=${encodeURIComponent(part.reference)}`}>
                  <PackagePlus className="size-4" aria-hidden />
                  {t('stock.receipts.action')}
                </Link>
              </Button>
            )}
            {canValidate && (
              <Button variant="outline" onClick={() => setDialog('inventory')}>
                <ClipboardCheck className="size-4" aria-hidden />
                {t('stock.inventory.action')}
              </Button>
            )}
            {canWrite && !part.openPurchaseRequest && (
              <Button variant="outline" onClick={() => setDialog('purchase')}>
                <FileText className="size-4" aria-hidden />
                {t('stock.purchaseRequests.create')}
              </Button>
            )}
            {canWrite && (
              <Button variant="outline" onClick={() => setDialog('edit')}>
                <Pencil className="size-4" aria-hidden />
                {t('common.edit')}
              </Button>
            )}
          </>
        }
      />

      <StockFigures part={part} costs={costs} />

      {part.openPurchaseRequest && (
        <p className="flex flex-wrap items-center gap-2 rounded-md border bg-muted/40 p-3 text-sm">
          {t('stock.purchaseRequests.openForPart')}
          <Link to={`/stock/purchase-requests?highlight=${part.openPurchaseRequest.id}`} className="font-medium underline">
            <bdi dir="ltr">{part.openPurchaseRequest.number}</bdi>
          </Link>
          <PurchaseRequestStatusBadge status={part.openPurchaseRequest.status} />
        </p>
      )}

      <Tabs value={tab} onValueChange={(value) => setSearchParams(value === 'movements' ? {} : { tab: value }, { replace: true })}>
        <TabsList aria-label={t('stock.parts.tabsLabel')}>
          {visibleTabs.map((value) => (
            <TabsTrigger key={value} value={value}>{t(`stock.tabs.${value}`)}</TabsTrigger>
          ))}
        </TabsList>
        <TabsContent value="movements"><MovementsTab part={part} costs={costs} /></TabsContent>
        <TabsContent value="reorder"><ReorderTab part={part} /></TabsContent>
        <TabsContent value="suppliers"><SuppliersTab part={part} costs={costs} /></TabsContent>
        <TabsContent value="equipment"><CompatibleEquipmentTab partId={part.id} /></TabsContent>
        {canSeeReservations && (
          <TabsContent value="reservations"><ReservationsTab part={part} /></TabsContent>
        )}
      </Tabs>

      {dialog === 'edit' && <PartFormDialog part={part} onClose={() => setDialog(null)} />}
      {dialog === 'inventory' && <InventoryDialog part={part} onClose={() => setDialog(null)} />}
      {dialog === 'purchase' && <PurchaseRequestDialog part={part} onClose={() => setDialog(null)} />}
    </div>
  )
}

function StockFigures({ part, costs }: { part: Part; costs: boolean }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const figures = [
    { id: 'onHand', label: t('stock.fields.onHand'), value: formatQuantity(part.quantityOnHand, part.unit, lang) },
    { id: 'reserved', label: t('stock.fields.reserved'), value: formatQuantity(part.quantityReserved, part.unit, lang) },
    { id: 'available', label: t('stock.fields.available'), value: formatQuantity(part.quantityAvailable, part.unit, lang), strong: true },
    {
      id: 'minStock',
      label: t('stock.fields.minStock'),
      value: formatQuantity(part.minStock, part.unit, lang),
      hint: t('stock.fields.safetyStockValue', { value: formatQuantity(part.safetyStock, part.unit, lang) }),
    },
    ...(costs
      ? [
          { id: 'pmp', label: t('stock.fields.averageUnitCost'), value: formatMoney(part.averageUnitCost, lang) },
          { id: 'value', label: t('stock.fields.stockValue'), value: formatMoney(part.stockValue, lang) },
        ]
      : []),
  ]
  return (
    <dl className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
      {figures.map((f) => (
        <Card key={f.id} className={f.strong && part.belowMinimum ? 'border-destructive' : undefined}>
          <CardContent className="flex flex-col gap-1 pt-4">
            <dt className="text-xs text-muted-foreground">{f.label}</dt>
            <dd className={f.strong ? 'text-xl font-semibold' : 'text-lg font-medium'} data-testid={`figure-${f.id}`}>{f.value}</dd>
            {f.hint && <dd className="text-xs text-muted-foreground">{f.hint}</dd>}
          </CardContent>
        </Card>
      ))}
    </dl>
  )
}

function MovementsTab({ part, costs }: { part: Part; costs: boolean }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const [page, setPage] = useState(0)
  const query = useQuery({
    queryKey: ['parts', 'movements', part.id, page],
    queryFn: () => partsApi.movements(part.id, page, 20),
    placeholderData: keepPreviousData,
  })
  const data = query.data
  return (
    <Card>
      <DataTable
        caption={t('stock.tabs.movements')}
        columns={[
          { id: 'date', header: t('stock.fields.date'), className: 'whitespace-nowrap', cell: (m) => formatDateTime(m.occurredAt, lang) },
          { id: 'type', header: t('stock.fields.movementType'), cell: (m) => <MovementTypeBadge type={m.type} /> },
          {
            id: 'quantity',
            header: t('stock.fields.quantity'),
            className: 'whitespace-nowrap text-end',
            headerClassName: 'text-end',
            cell: (m) => <bdi dir="ltr">{signedQuantity(m.signedQuantity, lang)} {part.unit}</bdi>,
          },
          ...(costs
            ? [{
                id: 'unitCost',
                header: t('stock.fields.unitCost'),
                className: 'whitespace-nowrap text-end',
                headerClassName: 'text-end',
                cell: (m: StockMovement) => formatMoney(m.unitCost, lang),
              }]
            : []),
          {
            id: 'reference',
            header: t('stock.fields.origin'),
            cell: (m) => m.workOrder ? (
              <Link to={`/work-orders/${m.workOrder.id}?tab=parts`} className="underline"><bdi dir="ltr">{m.workOrder.number}</bdi></Link>
            ) : m.purchaseRequest ? (
              <bdi dir="ltr">{m.purchaseRequest.number}</bdi>
            ) : '—',
          },
          { id: 'by', header: t('stock.fields.performedBy'), cell: (m) => m.performedBy?.name ?? t('stock.systemActor') },
          { id: 'reason', header: t('stock.fields.reason'), cell: (m) => m.reason ?? '' },
        ]}
        rows={data?.content}
        getRowId={(m) => m.id}
        loading={query.isPending}
        error={query.isError ? errorMessage(query.error, t) : null}
        emptyMessage={t('stock.movements.empty')}
        pagination={data && { page: data.page, totalPages: data.totalPages, totalElements: data.totalElements, onPageChange: setPage }}
      />
    </Card>
  )
}

function ReorderTab({ part }: { part: Part }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const query = useQuery({ queryKey: ['parts', 'reorder', part.id], queryFn: () => partsApi.reorderPoint(part.id) })
  if (query.isPending) return <p className="text-muted-foreground">{t('common.loading')}</p>
  if (query.isError) return <p role="alert" className="text-destructive">{errorMessage(query.error, t)}</p>
  const r = query.data
  const formulas = reorderFormulas(r, lang)
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">{t('stock.reorder.title')}</CardTitle>
        <p className="text-sm text-muted-foreground">
          {t('stock.reorder.window', { days: r.windowDays, from: formatDate(r.from, lang), to: formatDate(r.to, lang) })}
        </p>
      </CardHeader>
      <CardContent className="grid gap-4 sm:grid-cols-2">
        <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
          <dt className="text-muted-foreground">{t('stock.reorder.consumed')}</dt>
          <dd>{formatQuantity(r.consumedQuantity, part.unit, lang)}</dd>
          <dt className="text-muted-foreground">{t('stock.reorder.averageDaily')}</dt>
          <dd>{formatQuantity(r.averageDailyConsumption, part.unit, lang)}</dd>
          <dt className="text-muted-foreground">{t('stock.reorder.leadTime')}</dt>
          <dd>{t('stock.reorder.days', { count: r.leadTimeDays })} <span className="text-muted-foreground">({leadTimeSourceLabel(r, t)})</span></dd>
          <dt className="text-muted-foreground">{t('stock.fields.safetyStock')}</dt>
          <dd>{formatQuantity(r.safetyStock, part.unit, lang)}</dd>
          <dt className="text-muted-foreground">{t('stock.reorder.orderCycle')}</dt>
          <dd>{t('stock.reorder.days', { count: r.orderCycleDays })}</dd>
        </dl>
        <div className="flex flex-col gap-3">
          <div className="rounded-md border p-3">
            <p className="text-xs text-muted-foreground">{t('stock.reorder.reorderPoint')}</p>
            <p className="text-lg font-semibold">{formatQuantity(r.reorderPoint, part.unit, lang)}</p>
            <p className="text-xs text-muted-foreground">{t('stock.reorder.reorderFormulaLegend')}</p>
            <p className="font-mono text-xs" dir="ltr" data-testid="reorder-formula">{formulas.reorderPoint}</p>
          </div>
          <div className="rounded-md border p-3">
            <p className="text-xs text-muted-foreground">{t('stock.reorder.suggested')}</p>
            <p className="text-lg font-semibold">{formatQuantity(r.suggestedQuantity, part.unit, lang)}</p>
            <p className="text-xs text-muted-foreground">{t('stock.reorder.suggestedFormulaLegend')}</p>
            <p className="font-mono text-xs" dir="ltr">{formulas.suggested}</p>
          </div>
          <p role="status" className={r.belowReorderPoint ? 'text-sm font-medium text-destructive' : 'text-sm text-muted-foreground'}>
            {t(r.belowReorderPoint ? 'stock.reorder.belowReorderPoint' : 'stock.reorder.aboveReorderPoint')}
          </p>
        </div>
      </CardContent>
    </Card>
  )
}

function SuppliersTab({ part, costs }: { part: Part; costs: boolean }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const query = useQuery({ queryKey: ['parts', 'suppliers', part.id], queryFn: () => partsApi.suppliers(part.id) })
  return (
    <Card>
      <DataTable
        caption={t('stock.tabs.suppliers')}
        columns={[
          {
            id: 'name',
            header: t('stock.fields.supplier'),
            cell: (s) => (
              <span className="flex items-center gap-2">
                {s.supplierName}
                {s.preferred && <span className="rounded bg-accent/15 px-1.5 text-xs">{t('stock.suppliers.preferred')}</span>}
              </span>
            ),
          },
          { id: 'ref', header: t('stock.suppliers.reference'), cell: (s) => s.supplierReference ? <bdi dir="ltr">{s.supplierReference}</bdi> : '—' },
          ...(costs
            ? [{ id: 'price', header: t('stock.suppliers.unitPrice'), cell: (s: { unitPrice: number | null }) => formatMoney(s.unitPrice, lang) || '—' }]
            : []),
          { id: 'lead', header: t('stock.reorder.leadTime'), cell: (s) => s.leadTimeDays == null ? '—' : t('stock.reorder.days', { count: s.leadTimeDays }) },
        ]}
        rows={query.data}
        getRowId={(s) => s.supplierId}
        loading={query.isPending}
        error={query.isError ? errorMessage(query.error, t) : null}
        emptyMessage={t('stock.suppliers.empty')}
      />
    </Card>
  )
}

function CompatibleEquipmentTab({ partId }: { partId: string }) {
  const { t } = useTranslation()
  const query = useQuery({ queryKey: ['parts', 'equipment', partId], queryFn: () => partsApi.equipment(partId) })
  return (
    <Card>
      <DataTable
        caption={t('stock.tabs.equipment')}
        columns={[
          {
            id: 'code',
            header: t('equipment.fields.code'),
            cell: (e) => <Link to={`/equipment/${e.id}`} className="font-mono underline"><bdi dir="ltr">{e.code}</bdi></Link>,
          },
          { id: 'name', header: t('equipment.fields.name'), cell: (e) => e.name },
          { id: 'family', header: t('equipment.fields.family'), cell: (e) => t(`equipment.family.${e.family}`) },
        ]}
        rows={query.data}
        getRowId={(e) => e.id}
        loading={query.isPending}
        error={query.isError ? errorMessage(query.error, t) : null}
        emptyMessage={t('stock.equipment.empty')}
      />
    </Card>
  )
}

function ReservationsTab({ part }: { part: Part }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const query = useQuery({ queryKey: ['parts', 'reservations', part.id], queryFn: () => partsApi.reservations(part.id) })
  return (
    <Card>
      <DataTable
        caption={t('stock.tabs.reservations')}
        columns={[
          {
            id: 'number',
            header: t('workOrders.fields.number'),
            cell: (r) => <Link to={`/work-orders/${r.workOrderId}?tab=parts`} className="underline"><bdi dir="ltr">{r.number}</bdi></Link>,
          },
          { id: 'title', header: t('workOrders.fields.title'), cell: (r) => r.title },
          { id: 'equipment', header: t('workOrders.fields.equipment'), cell: (r) => <bdi dir="ltr">{r.equipmentCode}</bdi> },
          { id: 'status', header: t('workOrders.fields.status'), cell: (r) => <WorkOrderStatusBadge status={r.status} /> },
          { id: 'planned', header: t('workOrders.fields.plannedStart'), cell: (r) => formatDateTime(r.plannedStart, lang) || '—' },
          { id: 'qty', header: t('stock.fields.reserved'), cell: (r) => formatQuantity(r.quantityReserved, part.unit, lang) },
        ]}
        rows={query.data}
        getRowId={(r) => r.workOrderId}
        loading={query.isPending}
        error={query.isError ? errorMessage(query.error, t) : null}
        emptyMessage={t('stock.reservations.empty')}
      />
    </Card>
  )
}
