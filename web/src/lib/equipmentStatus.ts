import type { StatusTone } from '@/components/StatusBadge'
import type { EquipmentStatus } from './types'

/** Code couleur EF-07 : en marche vert, en panne rouge, en maintenance orange, hors service gris. */
export const EQUIPMENT_STATUS_TONE: Record<EquipmentStatus, StatusTone> = {
  RUNNING: 'success',
  DOWN: 'danger',
  UNDER_MAINTENANCE: 'warning',
  OUT_OF_SERVICE: 'neutral',
}
