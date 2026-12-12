import type { TFunction } from 'i18next'
import type { StatusTone } from '@/components/StatusBadge'
import type {
  AlertStatus,
  AppNotification,
  FailureCodeRef,
  Priority,
  WorkOrderStatus,
  WorkOrderSummary,
  WorkRequestStatus,
} from './types'

export const PRIORITY_TONES: Record<Priority, StatusTone> = {
  LOW: 'neutral',
  MEDIUM: 'info',
  HIGH: 'warning',
  CRITICAL: 'danger',
}

export const WORK_REQUEST_STATUS_TONES: Record<WorkRequestStatus, StatusTone> = {
  NEW: 'warning',
  ACCEPTED: 'info',
  REJECTED: 'neutral',
  CONVERTED: 'success',
}

/** Alertes de seuil (ADR 0011) : nouvelle en rouge, prise en compte en orange, résolue en vert. */
export const ALERT_STATUS_TONES: Record<AlertStatus, StatusTone> = {
  NEW: 'danger',
  ACKNOWLEDGED: 'warning',
  RESOLVED: 'success',
}

export const WORK_ORDER_STATUS_TONES: Record<WorkOrderStatus, StatusTone> = {
  NEW: 'neutral',
  PLANNED: 'info',
  IN_PROGRESS: 'warning',
  WAITING_PARTS: 'danger',
  DONE: 'success',
  CLOSED: 'success',
  CANCELLED: 'neutral',
}

/** Libellé d'un code de panne dans la langue de l'interface (repli sur le français). */
export function failureCodeLabel(code: FailureCodeRef | null | undefined, language?: string): string {
  if (!code) return ''
  const label = language === 'ar' && code.labelAr ? code.labelAr : code.labelFr
  return `${code.code} — ${label}`
}

export function localizedLabel(labelFr: string, labelAr: string | null | undefined, language?: string): string {
  return language === 'ar' && labelAr ? labelAr : labelFr
}

/** Ce qu'il faut demander à l'utilisateur avant d'envoyer une transition (ADR 0009). */
export interface TransitionNeeds {
  /** Annulation et réouverture : commentaire obligatoire. */
  comment: boolean
  /** Passage DONE avec un arrêt ouvert : heure de remise en marche obligatoire. */
  restartTime: boolean
  /** Réouverture DONE → IN_PROGRESS : case « la machine est de nouveau à l'arrêt ». */
  stoppedAgain: boolean
  /** Aucun champ à saisir : la transition peut partir directement (après le glisser-déposer). */
  direct: boolean
}

export function isReopen(from: WorkOrderStatus, to: WorkOrderStatus) {
  return from === 'DONE' && to === 'IN_PROGRESS'
}

export function transitionNeeds(order: Pick<WorkOrderSummary, 'status' | 'downtimeStart' | 'downtimeEnd'>,
  to: WorkOrderStatus): TransitionNeeds {
  const reopen = isReopen(order.status, to)
  const comment = to === 'CANCELLED' || reopen
  const restartTime = to === 'DONE' && !!order.downtimeStart && !order.downtimeEnd
  // La clôture valide le rapport : on la confirme toujours, même sans champ.
  const direct = !comment && !restartTime && to !== 'CLOSED'
  return { comment, restartTime, stoppedAgain: reopen, direct }
}

export type KanbanColumnState = 'current' | 'allowed' | 'forbidden'

/** État d'une colonne du Kanban pendant le glisser d'une carte (colonnes interdites grisées). */
export function kanbanColumnState(order: Pick<WorkOrderSummary, 'status' | 'allowedTransitions'>,
  column: WorkOrderStatus): KanbanColumnState {
  if (order.status === column) return 'current'
  return order.allowedTransitions.includes(column) ? 'allowed' : 'forbidden'
}

export function formatMinutes(minutes: number | null | undefined, t: TFunction): string {
  if (minutes === null || minutes === undefined) return ''
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  // Unités traduites (« 2 h 15 », « 2 س 15 ») : en arabe, une unité latine inverse l'affichage.
  return h === 0
    ? t('common.durationMinutes', { minutes: m })
    : t('common.durationHours', { hours: h, minutes: String(m).padStart(2, '0') })
}

/** Intervalle de sondage du compteur (pas de WebSocket en phase 3). */
export const NOTIFICATION_POLL_MS = 30_000

/** Page ouverte par un clic sur la notification. */
export function notificationTarget(notification: AppNotification, operatorPortal: boolean): string {
  if (notification.entityType === 'WorkOrder') return `/work-orders/${notification.entityId}`
  if (notification.entityType === 'Alert') return `/alerts?open=${notification.entityId}`
  if (notification.entityType === 'Part') return `/stock/parts/${notification.entityId}`
  if (notification.entityType === 'SyncConflict') return `/sync-conflicts?open=${notification.entityId}`
  if (operatorPortal) return '/portal'
  return `/work-requests?open=${notification.entityId}`
}
