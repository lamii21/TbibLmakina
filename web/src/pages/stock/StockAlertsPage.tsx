import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { DataTable } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { StatusBadge } from '@/components/StatusBadge'
import { PurchaseRequestStatusBadge } from '@/components/stock/StockBadges'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { stockApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatQuantity } from '@/lib/stock'
import type { StockAlert } from '@/lib/types'
import { PurchaseRequestDialog } from './PurchaseRequestDialog'

/**
 * Tableau des alertes de stock (EF-33) : pièces dont le disponible est sous le seuil, triées par
 * criticité puis manque ; la DA ouverte (automatique ou manuelle) est affichée, sinon on en crée une.
 */
export function StockAlertsPage() {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const { hasPermission } = useAuth()
  const canWrite = hasPermission('STOCK_WRITE')
  const [requestFor, setRequestFor] = useState<StockAlert | null>(null)
  const query = useQuery({ queryKey: ['stock', 'alerts'], queryFn: stockApi.alerts, refetchInterval: 60_000 })

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('stock.alerts.title')}
        description={t('stock.alerts.subtitle')}
        breadcrumbs={[{ label: t('stock.parts.title'), to: '/stock' }, { label: t('stock.alerts.title') }]}
      />
      <Card>
        <DataTable
          caption={t('stock.alerts.title')}
          columns={[
            {
              id: 'part',
              header: t('stock.fields.reference'),
              cell: (a) => (
                <div className="flex flex-col">
                  <Link to={`/stock/parts/${a.partId}`} className="font-medium underline"><bdi dir="ltr">{a.reference}</bdi></Link>
                  <span className="text-xs text-muted-foreground">{a.name}</span>
                </div>
              ),
            },
            {
              id: 'criticality',
              header: t('stock.fields.criticality'),
              cell: (a) => (
                <StatusBadge tone={a.criticality === 'A' ? 'danger' : a.criticality === 'B' ? 'warning' : 'neutral'} dot={false}>
                  {t(`equipment.criticality.${a.criticality}`)}
                </StatusBadge>
              ),
            },
            { id: 'available', header: t('stock.fields.available'), className: 'whitespace-nowrap', cell: (a) => formatQuantity(a.quantityAvailable, a.unit, lang) },
            { id: 'min', header: t('stock.fields.minStock'), className: 'whitespace-nowrap', cell: (a) => formatQuantity(a.minStock, a.unit, lang) },
            {
              id: 'shortage',
              header: t('stock.alerts.shortage'),
              className: 'whitespace-nowrap font-medium text-destructive',
              cell: (a) => formatQuantity(a.shortage, a.unit, lang),
            },
            {
              id: 'purchase',
              header: t('stock.alerts.purchaseRequest'),
              cell: (a) =>
                a.openPurchaseRequest ? (
                  <span className="flex flex-wrap items-center gap-2">
                    <Link to={`/stock/purchase-requests?highlight=${a.openPurchaseRequest.id}`} className="underline">
                      <bdi dir="ltr">{a.openPurchaseRequest.number}</bdi>
                    </Link>
                    <PurchaseRequestStatusBadge status={a.openPurchaseRequest.status} />
                  </span>
                ) : canWrite ? (
                  <Button size="sm" variant="outline" onClick={() => setRequestFor(a)}>{t('stock.purchaseRequests.create')}</Button>
                ) : (
                  <span className="text-muted-foreground">{t('stock.alerts.noPurchaseRequest')}</span>
                ),
            },
          ]}
          rows={query.data}
          getRowId={(a) => a.partId}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={t('stock.alerts.empty')}
        />
      </Card>
      {requestFor && (
        <PurchaseRequestDialog
          part={{ id: requestFor.partId, reference: requestFor.reference, unit: requestFor.unit }}
          onClose={() => setRequestFor(null)}
        />
      )}
    </div>
  )
}
