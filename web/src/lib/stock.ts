import type { TFunction } from 'i18next'
import type { StatusTone } from '@/components/StatusBadge'
import { formatNumber } from './format'
import type { MovementType, Part, Permission, PurchaseRequestStatus, ReorderPoint } from './types'

/**
 * Règles d'affichage du module Stock (ADR 0013). Les quantités, le PMP, le seuil et le point de
 * commande viennent toujours de l'API : le web ne recalcule jamais un stock.
 */

/** Coûts (PMP, valeur, coût des pièces d'un OT) : KPI_READ_ALL ou KPI_READ_STOCK, comme l'API. */
export function canSeeCosts(hasPermission: (...permissions: Permission[]) => boolean): boolean {
  return hasPermission('KPI_READ_ALL', 'KPI_READ_STOCK')
}

/** « MAG-CAS · A · 03 » ; « — » sans emplacement. */
export function partLocation(part: Pick<Part, 'warehouse' | 'aisle' | 'bin'>): string {
  const parts = [part.warehouse, part.aisle, part.bin].filter((value): value is string => !!value && value.trim() !== '')
  return parts.length ? parts.join(' · ') : '—'
}

/**
 * Quantité avec son unité, chiffres latins dans les deux langues (« 12,5 L »). En arabe, la
 * quantité est isolée en LTR (U+2066 … U+2069) pour ne pas devenir « L 12,5 » dans un texte RTL.
 */
export function formatQuantity(value: number | null | undefined, unit: string, language?: string): string {
  if (value === null || value === undefined) return '—'
  const text = `${formatNumber(value, language)} ${unit}`
  return language === 'ar' ? `⁦${text}⁩` : text
}

export type StockLevel = 'OUT' | 'BELOW' | 'LOW' | 'OK'

/**
 * Niveau d'une pièce : rupture (disponible ≤ 0 avec un seuil), sous le seuil (alerte de l'API),
 * bas (sous seuil + stock de sécurité), ou normal.
 */
export function stockLevel(part: Pick<Part, 'quantityAvailable' | 'minStock' | 'safetyStock' | 'belowMinimum'>): StockLevel {
  if (part.belowMinimum && part.quantityAvailable <= 0) return 'OUT'
  if (part.belowMinimum) return 'BELOW'
  if (part.minStock > 0 && part.quantityAvailable < part.minStock + part.safetyStock) return 'LOW'
  return 'OK'
}

export const STOCK_LEVEL_TONE: Record<StockLevel, StatusTone> = {
  OUT: 'danger',
  BELOW: 'danger',
  LOW: 'warning',
  OK: 'success',
}

export const MOVEMENT_TONE: Record<MovementType, StatusTone> = {
  RECEIPT: 'success',
  ISSUE: 'info',
  RETURN: 'neutral',
  ADJUSTMENT: 'warning',
}

export const PURCHASE_REQUEST_TONE: Record<PurchaseRequestStatus, StatusTone> = {
  DRAFT: 'neutral',
  SENT: 'info',
  RECEIVED: 'success',
  CANCELLED: 'neutral',
}

/** Quantité signée lisible : « +5 », « −2 » (vrai signe moins, isolé en LTR à l'affichage). */
export function signedQuantity(value: number, language?: string): string {
  if (value > 0) return `+${formatNumber(value, language)}`
  if (value < 0) return `−${formatNumber(-value, language)}`
  return formatNumber(0, language)
}

/** Écart d'inventaire (compté − physique) ; null tant que la quantité comptée n'est pas valide. */
export function inventoryGap(counted: string, onHand: number): number | null {
  const value = Number(counted.replace(',', '.'))
  if (counted.trim() === '' || !Number.isFinite(value) || value < 0) return null
  return Math.round((value - onHand) * 1000) / 1000
}

/** Nombre décimal saisi (virgule acceptée) ; null si vide ou invalide. */
export function parseDecimal(value: string): number | null {
  if (value.trim() === '') return null
  const parsed = Number(value.trim().replace(',', '.'))
  return Number.isFinite(parsed) ? parsed : null
}

/**
 * Formule du point de commande (EI-14) avec les valeurs de l'API :
 * « 0,0889 × 10 + 1 = 1,89 » et « ⌈1,89 + 0,0889 × 30 − 2⌉ = 3 ».
 */
export function reorderFormulas(r: ReorderPoint, language?: string): { reorderPoint: string; suggested: string } {
  const n = (value: number, digits = 4) => formatNumber(value, language, digits)
  return {
    reorderPoint: `${n(r.averageDailyConsumption)} × ${n(r.leadTimeDays, 0)} + ${n(r.safetyStock)} = ${n(r.reorderPoint, 2)}`,
    suggested: `⌈${n(r.reorderPoint, 2)} + ${n(r.averageDailyConsumption)} × ${n(r.orderCycleDays, 0)} − ${n(r.quantityAvailable)}⌉ = ${n(r.suggestedQuantity, 0)}`,
  }
}

/** Libellé de la source du délai fournisseur (fiche pièce, fournisseur, valeur par défaut). */
export function leadTimeSourceLabel(r: ReorderPoint, t: TFunction): string {
  return t(`stock.reorder.leadTimeSource.${r.leadTimeSource}`, { supplier: r.supplier?.name ?? '' })
}
