import type { StatusTone } from '@/components/StatusBadge'
import type { SyncConflict, SyncConflictKind, SyncConflictResolution } from './types'

/**
 * Règles d'affichage des conflits de synchronisation (ADR 0015). Le web ne tranche rien lui-même :
 * l'effet d'une décision est appliqué par l'API, ces règles disent seulement quoi montrer.
 */

/** Valeur « serveur » d'un ajout tardif d'un technicien retiré de l'OT. */
export const REMOVED_FROM_WORK_ORDER = 'REMOVED_FROM_WORK_ORDER'

export const SYNC_CONFLICT_TONES: Record<SyncConflictKind, StatusTone> = {
  FIELD: 'info',
  LATE_UPDATE: 'warning',
  STATUS_ROLLBACK: 'danger',
  CANCELLED_WORK: 'danger',
  LATE_ADDITION: 'warning',
}

export type ConflictFamily = 'field' | 'transition' | 'addition'

export function conflictFamily(kind: SyncConflictKind): ConflictFamily {
  if (kind === 'FIELD' || kind === 'LATE_UPDATE') return 'field'
  if (kind === 'STATUS_ROLLBACK' || kind === 'CANCELLED_WORK') return 'transition'
  return 'addition'
}

/** Commentaire exigé seulement pour appliquer une transition refusée : il entre dans l'historique de l'OT. */
export function commentRequired(kind: SyncConflictKind, resolution: SyncConflictResolution): boolean {
  return resolution === 'TAKE_MOBILE' && conflictFamily(kind) === 'transition'
}

export type AdditionCause = 'REMOVED' | 'CLOSED' | 'CANCELLED'

export function additionCause(conflict: SyncConflict): AdditionCause {
  if (conflict.serverValue === REMOVED_FROM_WORK_ORDER) return 'REMOVED'
  return conflict.serverValue === 'CANCELLED' ? 'CANCELLED' : 'CLOSED'
}

export type FieldDisplay = 'code' | 'checkbox' | 'measure' | 'text'

/** Manière d'afficher la valeur d'un champ en conflit (rapport ou étape de gamme). */
export function fieldDisplay(conflict: Pick<SyncConflict, 'field' | 'taskId'>): FieldDisplay {
  if (conflict.taskId) {
    if (conflict.field === 'checked') return 'checkbox'
    if (conflict.field === 'measuredValue') return 'measure'
    return 'text'
  }
  return conflict.field?.endsWith('CodeId') ? 'code' : 'text'
}

/** La valeur actuelle n'est plus celle du bureau au moment du conflit : quelqu'un l'a modifiée depuis. */
export function currentValueChanged(conflict: SyncConflict): boolean {
  return (
    conflict.status === 'OPEN' &&
    conflictFamily(conflict.kind) === 'field' &&
    (conflict.currentValue ?? null) !== (conflict.serverValue ?? null)
  )
}

/** Mesure hors des seuils de l'étape (affichée en rouge, l'information est aussi écrite). */
export function outOfRange(value: string | null, task: SyncConflict['task']): boolean {
  if (value == null || value === '' || !task) return false
  const n = Number(value)
  if (Number.isNaN(n)) return false
  return (task.minValue != null && n < task.minValue) || (task.maxValue != null && n > task.maxValue)
}

/** Clé i18n (sous `syncConflicts.effects`) de l'effet exact d'une décision, affiché sous le bouton. */
export function effectKey(conflict: SyncConflict, resolution: SyncConflictResolution): string {
  const keep = resolution === 'KEEP_SERVER'
  switch (conflict.kind) {
    case 'FIELD':
      return keep ? 'field.keep' : 'field.take'
    case 'LATE_UPDATE':
      return keep ? 'field.keep' : conflict.workOrderStatus === 'CLOSED' ? 'lateUpdate.takeClosed' : 'field.take'
    case 'STATUS_ROLLBACK':
      return keep ? 'rollback.keep' : 'rollback.take'
    case 'CANCELLED_WORK':
      return keep ? 'cancelled.keep' : 'cancelled.take'
    case 'LATE_ADDITION': {
      const entity = conflict.subject?.entity ?? 'LABOR'
      if (entity === 'STOCK_MOVEMENT') return keep ? 'addition.keepMovement' : 'addition.takeMovement'
      return keep ? 'addition.keep' : 'addition.take'
    }
  }
}

/** Libellé (clé i18n sous `syncConflicts`) de l'objet du conflit, pour la liste. */
export function subjectKey(conflict: SyncConflict): string {
  if (conflict.kind === 'LATE_ADDITION') return `entities.${conflict.subject?.entity ?? 'LABOR'}`
  if (conflictFamily(conflict.kind) === 'transition') return 'subjects.status'
  if (conflict.taskId) return 'subjects.task'
  return `fields.${conflict.field ?? 'unknown'}`
}
