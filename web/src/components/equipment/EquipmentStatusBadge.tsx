import { useTranslation } from 'react-i18next'
import { StatusBadge } from '@/components/StatusBadge'
import { Badge } from '@/components/ui/badge'
import { EQUIPMENT_STATUS_TONE } from '@/lib/equipmentStatus'
import type { Criticality, EquipmentStatus } from '@/lib/types'

export function EquipmentStatusBadge({ status, className }: { status: EquipmentStatus; className?: string }) {
  const { t } = useTranslation()
  return (
    <StatusBadge tone={EQUIPMENT_STATUS_TONE[status]} className={className}>
      {t(`equipment.status.${status}`)}
    </StatusBadge>
  )
}

/** Criticité ABC (EF-02) : A = arrêt de production. */
export function CriticalityBadge({ criticality }: { criticality: Criticality }) {
  const { t } = useTranslation()
  return (
    <Badge
      variant={criticality === 'A' ? 'destructive' : criticality === 'B' ? 'accent' : 'muted'}
      title={t(`equipment.criticality.${criticality}`)}
    >
      {criticality}
      <span className="sr-only"> : {t(`equipment.criticality.${criticality}`)}</span>
    </Badge>
  )
}
