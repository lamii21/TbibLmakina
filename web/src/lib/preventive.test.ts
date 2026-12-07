import { describe, expect, it } from 'vitest'
import i18n from '@/i18n'
import { formatNumber } from './format'
import {
  addMonths,
  dueState,
  emptyPlanForm,
  formToPayload,
  intervalLabel,
  loadLevel,
  monthEnd,
  monthGrid,
  moveItem,
  overdueLabel,
  parseDecimal,
  validatePlanForm,
  type PlanFormValues,
} from './preventive'
import type { PlanSchedule } from './types'

const schedule = (overrides: Partial<PlanSchedule> = {}): PlanSchedule => ({
  lastDoneDate: null, lastDoneMeterValue: null, nextDueDate: '2026-12-20', nextDueMeterValue: null,
  projectedMeterDueDate: null, effectiveDueDate: '2026-12-20', meterRatePerDay: null, overdueDays: 0,
  overdueMeterUnits: null, overdue: false, dueNow: false, reason: 'CALENDAR', ...overrides,
})

const form = (overrides: Partial<PlanFormValues> = {}): PlanFormValues => ({
  ...emptyPlanForm('eq-1', '2026-12-07'), name: 'Graissage', ...overrides,
})

describe('intervalLabel (EF-21)', () => {
  const fr = i18n.getFixedT('fr')
  const meter = { id: 'm', name: 'Heures', unit: 'h', currentValue: 100, lastReadingAt: null }
  it('décrit un plan calendaire, compteur ou mixte', () => {
    expect(intervalLabel({ triggerType: 'CALENDAR', intervalValue: 3, intervalUnit: 'MONTH', meterInterval: null, meter: null }, fr))
      .toBe('Tous les 3 mois')
    expect(intervalLabel({ triggerType: 'CALENDAR', intervalValue: 1, intervalUnit: 'WEEK', meterInterval: null, meter: null }, fr))
      .toBe('Toutes les semaines')
    expect(intervalLabel({ triggerType: 'METER', intervalValue: null, intervalUnit: null, meterInterval: 500, meter }, fr))
      .toBe('Toutes les 500 h')
    expect(intervalLabel({ triggerType: 'MIXED', intervalValue: 6, intervalUnit: 'MONTH', meterInterval: 2000, meter }, fr))
      .toBe(`Tous les 6 mois ou toutes les ${formatNumber(2000)} h, le premier atteint`)
  })
})

describe('dueState', () => {
  it('ordonne retard, à réaliser, bientôt, à jour et inactif', () => {
    const today = '2026-12-07'
    expect(dueState({ active: true, schedule: schedule({ overdue: true, dueNow: true }) }, today)).toBe('overdue')
    expect(dueState({ active: true, schedule: schedule({ dueNow: true }) }, today)).toBe('due')
    expect(dueState({ active: true, schedule: schedule({ effectiveDueDate: '2026-12-14' }) }, today)).toBe('soon')
    expect(dueState({ active: true, schedule: schedule({ effectiveDueDate: '2026-12-15' }) }, today)).toBe('ok')
    expect(dueState({ active: false, schedule: schedule({ overdue: true }) }, today)).toBe('inactive')
  })

  it('formule le retard en jours et en unités du compteur', () => {
    const fr = i18n.getFixedT('fr')
    expect(overdueLabel(schedule({ overdue: true, overdueDays: 3, overdueMeterUnits: 12 }), 'h', fr)).toBe('en retard de 3 jours, en retard de 12 h')
    expect(overdueLabel(schedule({ overdue: true, overdueDays: 1 }), undefined, fr)).toBe('en retard de 1 jour')
  })
})

describe('formulaire du plan', () => {
  it('accepte la virgule décimale et refuse le texte', () => {
    expect(parseDecimal('12,5')).toBe(12.5)
    expect(parseDecimal(' ')).toBeNull()
    expect(parseDecimal('abc')).toBeNaN()
  })

  it('exige un compteur et un intervalle pour un plan par compteur ou mixte', () => {
    const errors = validatePlanForm(form({ triggerType: 'MIXED', meterId: '', meterInterval: '0' }))
    expect(errors.meterId).toBe('preventive.errors.meterRequired')
    expect(errors.meterInterval).toBe('preventive.errors.positive')
    expect(validatePlanForm(form({ triggerType: 'CALENDAR', intervalValue: '0' })).intervalValue).toBeDefined()
    expect(validatePlanForm(form())).toEqual({})
  })

  it("contrôle les étapes : libellé obligatoire, minimum ≤ maximum d'une mesure", () => {
    const errors = validatePlanForm(form({
      tasks: [
        { key: 'a', type: 'CHECK', label: ' ', unit: '', minValue: '', maxValue: '' },
        { key: 'b', type: 'MEASURE', label: 'Pression', unit: 'bar', minValue: '8', maxValue: '6' },
      ],
    }))
    expect(errors['tasks.0.label']).toBe('preventive.errors.required')
    expect(errors['tasks.1.minValue']).toBe('preventive.errors.range')
  })

  it("envoie la gamme dans l'ordre de la liste, sans seuils hors des mesures", () => {
    const payload = formToPayload(form({
      triggerType: 'METER', meterId: 'm-1', meterInterval: '500', requiredSkills: 'électricité, , hydraulique',
      tasks: [
        { key: 'a', id: 't-1', type: 'MEASURE', label: ' Pression ', unit: 'bar', minValue: '6', maxValue: '8,5' },
        { key: 'b', type: 'CHECK', label: 'Fuites', unit: 'x', minValue: '1', maxValue: '' },
      ],
    }), 4)
    expect(payload).toMatchObject({
      triggerType: 'METER', intervalValue: null, intervalUnit: null, meterId: 'm-1', meterInterval: 500,
      requiredSkills: ['électricité', 'hydraulique'], version: 4,
    })
    expect(payload.tasks).toEqual([
      { id: 't-1', type: 'MEASURE', label: 'Pression', unit: 'bar', minValue: 6, maxValue: 8.5 },
      { id: undefined, type: 'CHECK', label: 'Fuites', unit: null, minValue: null, maxValue: null },
    ])
  })

  it('déplace une étape sans muter la liste', () => {
    const list = ['a', 'b', 'c']
    expect(moveItem(list, 0, 2)).toEqual(['b', 'c', 'a'])
    expect(moveItem(list, 2, 1)).toEqual(['a', 'c', 'b'])
    expect(moveItem(list, 0, 5)).toBe(list)
    expect(list).toEqual(['a', 'b', 'c'])
  })
})

describe('calendrier de charge (EF-24)', () => {
  it('calcule les mois et une grille commençant le lundi', () => {
    expect(addMonths('2026-12-01', 2)).toBe('2027-02-01')
    expect(monthEnd('2027-02-01')).toBe('2027-02-28')
    const grid = monthGrid('2026-12-01') // 1er décembre 2026 = mardi
    expect(grid[0]).toEqual([null, '2026-12-01', '2026-12-02', '2026-12-03', '2026-12-04', '2026-12-05', '2026-12-06'])
    expect(grid.flat().filter(Boolean)).toHaveLength(31)
    expect(grid.every((week) => week.length === 7)).toBe(true)
  })

  it('classe la charge du jour', () => {
    expect(loadLevel(0, 0)).toBe(0)
    expect(loadLevel(90, 1)).toBe(1)
    expect(loadLevel(300, 2)).toBe(2)
    expect(loadLevel(480, 3)).toBe(3)
  })
})
