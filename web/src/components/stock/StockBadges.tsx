import { useTranslation } from 'react-i18next'
import { StatusBadge } from '@/components/StatusBadge'
import { MOVEMENT_TONE, PURCHASE_REQUEST_TONE, STOCK_LEVEL_TONE, stockLevel } from '@/lib/stock'
import type { MovementType, Part, PurchaseRequestStatus } from '@/lib/types'

/** État de stock d'une pièce : rupture, sous le seuil, bas, en stock (texte toujours affiché). */
export function StockLevelBadge({ part }: { part: Pick<Part, 'quantityAvailable' | 'minStock' | 'safetyStock' | 'belowMinimum'> }) {
  const { t } = useTranslation()
  const level = stockLevel(part)
  return <StatusBadge tone={STOCK_LEVEL_TONE[level]}>{t(`stock.level.${level}`)}</StatusBadge>
}

export function MovementTypeBadge({ type }: { type: MovementType }) {
  const { t } = useTranslation()
  return (
    <StatusBadge tone={MOVEMENT_TONE[type]} dot={false}>
      {t(`stock.movementType.${type}`)}
    </StatusBadge>
  )
}

export function PurchaseRequestStatusBadge({ status }: { status: PurchaseRequestStatus }) {
  const { t } = useTranslation()
  return <StatusBadge tone={PURCHASE_REQUEST_TONE[status]}>{t(`stock.purchaseRequests.status.${status}`)}</StatusBadge>
}
