import { describe, expect, it } from 'vitest'
import {
  additionCause,
  commentRequired,
  currentValueChanged,
  effectKey,
  fieldDisplay,
  outOfRange,
  subjectKey,
} from './syncConflicts'
import type { SyncConflict } from './types'

const baseConflict: SyncConflict = {
  id: 'sc1', workOrderId: 'wo1', workOrderNumber: 'OT-2026-000042', equipmentCode: 'CAS-PRS-01', taskId: null,
  technician: { id: 't1', name: 'Imane Tazi' }, kind: 'FIELD', field: 'actionReport', baseValue: null,
  mobileValue: 'Joint changé', serverValue: 'Vérin remplacé', payload: {}, status: 'OPEN', resolution: null,
  resolvedBy: null, resolvedAt: null, resolutionComment: null, createdAt: '2026-12-12T08:00:00Z', version: 0,
  workOrderStatus: 'IN_PROGRESS', currentValue: 'Vérin remplacé', task: null, subject: null, linkedAdditions: 0,
}

describe('syncConflicts (ADR 0015)', () => {
  it("n'exige un commentaire que pour appliquer une transition refusée", () => {
    expect(commentRequired('STATUS_ROLLBACK', 'TAKE_MOBILE')).toBe(true)
    expect(commentRequired('CANCELLED_WORK', 'TAKE_MOBILE')).toBe(true)
    expect(commentRequired('CANCELLED_WORK', 'KEEP_SERVER')).toBe(false)
    expect(commentRequired('FIELD', 'TAKE_MOBILE')).toBe(false)
    expect(commentRequired('LATE_UPDATE', 'TAKE_MOBILE')).toBe(false)
    expect(commentRequired('LATE_ADDITION', 'TAKE_MOBILE')).toBe(false)
  })

  it("distingue la cause d'un ajout tardif", () => {
    expect(additionCause({ ...baseConflict, kind: 'LATE_ADDITION', serverValue: 'CANCELLED' })).toBe('CANCELLED')
    expect(additionCause({ ...baseConflict, kind: 'LATE_ADDITION', serverValue: 'CLOSED' })).toBe('CLOSED')
    expect(additionCause({ ...baseConflict, kind: 'LATE_ADDITION', serverValue: 'REMOVED_FROM_WORK_ORDER' })).toBe('REMOVED')
  })

  it('affiche un code, une case, une mesure ou un texte selon le champ', () => {
    expect(fieldDisplay({ field: 'causeCodeId', taskId: null })).toBe('code')
    expect(fieldDisplay({ field: 'actionReport', taskId: null })).toBe('text')
    expect(fieldDisplay({ field: 'checked', taskId: 'tk' })).toBe('checkbox')
    expect(fieldDisplay({ field: 'measuredValue', taskId: 'tk' })).toBe('measure')
    expect(fieldDisplay({ field: 'comment', taskId: 'tk' })).toBe('text')
  })

  it('signale une valeur modifiée depuis le conflit, seulement tant que le conflit est ouvert', () => {
    expect(currentValueChanged(baseConflict)).toBe(false)
    const changed = { ...baseConflict, currentValue: 'Autre texte' }
    expect(currentValueChanged(changed)).toBe(true)
    expect(currentValueChanged({ ...changed, status: 'RESOLVED' })).toBe(false)
    expect(currentValueChanged({ ...baseConflict, serverValue: null, currentValue: null })).toBe(false)
  })

  it('repère une mesure hors seuils', () => {
    const task = { label: 'Température', type: 'MEASURE' as const, unit: '°C', minValue: 20, maxValue: 60 }
    expect(outOfRange('65', task)).toBe(true)
    expect(outOfRange('19.5', task)).toBe(true)
    expect(outOfRange('40', task)).toBe(false)
    expect(outOfRange(null, task)).toBe(false)
    expect(outOfRange('40', null)).toBe(false)
  })

  it("décrit l'effet exact de chaque décision", () => {
    expect(effectKey(baseConflict, 'KEEP_SERVER')).toBe('field.keep')
    expect(effectKey({ ...baseConflict, kind: 'LATE_UPDATE', workOrderStatus: 'CLOSED' }, 'TAKE_MOBILE'))
      .toBe('lateUpdate.takeClosed')
    expect(effectKey({ ...baseConflict, kind: 'CANCELLED_WORK' }, 'TAKE_MOBILE')).toBe('cancelled.take')
    const movement = { ...baseConflict, kind: 'LATE_ADDITION' as const, subject: { entity: 'STOCK_MOVEMENT' } as SyncConflict['subject'] }
    expect(effectKey(movement, 'KEEP_SERVER')).toBe('addition.keepMovement')
    expect(subjectKey(movement)).toBe('entities.STOCK_MOVEMENT')
    expect(subjectKey({ ...baseConflict, kind: 'STATUS_ROLLBACK' })).toBe('subjects.status')
    expect(subjectKey(baseConflict)).toBe('fields.actionReport')
  })
})
