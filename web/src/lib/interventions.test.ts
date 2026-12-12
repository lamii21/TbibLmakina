import { describe, expect, it } from 'vitest'
import i18n from '@/i18n'
import { workOrder } from '@/test/fixtures'
import { formatMinutes, kanbanColumnState, notificationTarget, transitionNeeds } from './interventions'
import type { AppNotification } from './types'

describe('transitionNeeds (ADR 0009)', () => {
  it('envoie directement un démarrage ou une mise en attente', () => {
    expect(transitionNeeds(workOrder({ status: 'PLANNED' }), 'IN_PROGRESS')).toMatchObject({ direct: true, comment: false })
    expect(transitionNeeds(workOrder({ status: 'IN_PROGRESS' }), 'WAITING_PARTS').direct).toBe(true)
  })

  it("exige un commentaire pour l'annulation", () => {
    expect(transitionNeeds(workOrder({ status: 'NEW' }), 'CANCELLED')).toMatchObject({ comment: true, direct: false })
  })

  it("exige l'heure de remise en marche seulement si un arrêt est ouvert", () => {
    const open = workOrder({ status: 'IN_PROGRESS', downtimeStart: '2026-12-05T08:00:00Z', downtimeEnd: null })
    expect(transitionNeeds(open, 'DONE')).toMatchObject({ restartTime: true, direct: false })
    const none = workOrder({ status: 'IN_PROGRESS' })
    expect(transitionNeeds(none, 'DONE')).toMatchObject({ restartTime: false, direct: true })
  })

  it('demande commentaire et case « de nouveau à l’arrêt » pour la réouverture', () => {
    expect(transitionNeeds(workOrder({ status: 'DONE' }), 'IN_PROGRESS')).toEqual({
      comment: true, restartTime: false, stoppedAgain: true, direct: false,
    })
  })

  it('confirme toujours la clôture', () => {
    expect(transitionNeeds(workOrder({ status: 'DONE' }), 'CLOSED').direct).toBe(false)
  })
})

describe('kanbanColumnState', () => {
  it('grise les colonnes absentes de allowedTransitions', () => {
    const order = workOrder({ status: 'PLANNED', allowedTransitions: ['IN_PROGRESS', 'CANCELLED'] })
    expect(kanbanColumnState(order, 'PLANNED')).toBe('current')
    expect(kanbanColumnState(order, 'IN_PROGRESS')).toBe('allowed')
    expect(kanbanColumnState(order, 'DONE')).toBe('forbidden')
    expect(kanbanColumnState(order, 'NEW')).toBe('forbidden')
  })
})

describe('notificationTarget', () => {
  const base: AppNotification = {
    id: 'n1', type: 'WORK_REQUEST_CREATED', entityType: 'WorkRequest', entityId: 'wr1', payload: {},
    createdAt: '2026-12-05T08:00:00Z', readAt: null,
  }
  it('ouvre la DI dans la boîte de réception, ou le portail pour un opérateur', () => {
    expect(notificationTarget(base, false)).toBe('/work-requests?open=wr1')
    expect(notificationTarget({ ...base, type: 'WORK_REQUEST_REJECTED' }, true)).toBe('/portal')
  })
  it('ouvre le conflit de synchronisation dans la page des conflits (phase 7)', () => {
    expect(notificationTarget({ ...base, type: 'SYNC_CONFLICT', entityType: 'SyncConflict', entityId: 'sc1' }, false))
      .toBe('/sync-conflicts?open=sc1')
  })
  it("ouvre la fiche de l'OT affecté", () => {
    expect(notificationTarget({ ...base, type: 'WORK_ORDER_ASSIGNED', entityType: 'WorkOrder', entityId: 'wo1' }, false))
      .toBe('/work-orders/wo1')
  })
  it("ouvre l'OT préventif généré et la page des alertes (phase 4)", () => {
    expect(notificationTarget({ ...base, type: 'PREVENTIVE_WORK_ORDER_GENERATED', entityType: 'WorkOrder', entityId: 'wo2' }, false))
      .toBe('/work-orders/wo2')
    expect(notificationTarget({ ...base, type: 'ALERT_RAISED', entityType: 'Alert', entityId: 'al1' }, false))
      .toBe('/alerts?open=al1')
  })
})

it('formate une durée avec des unités traduites', async () => {
  // L'arabe est un morceau chargé à la demande : getFixedT ne le charge pas tout seul.
  await i18n.loadLanguages('ar')
  const fr = i18n.getFixedT('fr')
  const ar = i18n.getFixedT('ar')
  expect(formatMinutes(45, fr)).toBe('45 min')
  expect(formatMinutes(135, fr)).toBe('2 h 15')
  expect(formatMinutes(135, ar)).toBe('2 س 15')
  expect(formatMinutes(null, fr)).toBe('')
})
