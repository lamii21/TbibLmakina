import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { DataTable } from '@/components/DataTable'
import { StatusBadge } from '@/components/StatusBadge'
import { Card } from '@/components/ui/card'
import { partsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatQuantity } from '@/lib/stock'

/** Onglet Pièces de la fiche équipement (EF-30) : pièces compatibles et leur disponible. */
export function PartsTab({ equipmentId }: { equipmentId: string }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const query = useQuery({ queryKey: ['parts', 'equipment-parts', equipmentId], queryFn: () => partsApi.forEquipment(equipmentId) })
  return (
    <Card>
      <DataTable
        caption={t('equipment.tabs.parts')}
        columns={[
          {
            id: 'reference',
            header: t('stock.fields.reference'),
            cell: (p) => (
              <div className="flex flex-col">
                <Link to={`/stock/parts/${p.id}`} className="font-medium underline"><bdi dir="ltr">{p.reference}</bdi></Link>
                <span className="text-xs text-muted-foreground">{p.name}</span>
              </div>
            ),
          },
          { id: 'category', header: t('stock.fields.category'), cell: (p) => t(`stock.category.${p.category}`) },
          {
            id: 'available',
            header: t('stock.fields.available'),
            className: 'whitespace-nowrap',
            cell: (p) => (
              <span className="flex items-center gap-2">
                {formatQuantity(p.quantityAvailable, p.unit, lang)}
                {p.belowMinimum && <StatusBadge tone="danger">{t('stock.level.BELOW')}</StatusBadge>}
              </span>
            ),
          },
        ]}
        rows={query.data}
        getRowId={(p) => p.id}
        loading={query.isPending}
        error={query.isError ? errorMessage(query.error, t) : null}
        emptyMessage={t('stock.equipment.noParts')}
      />
    </Card>
  )
}
