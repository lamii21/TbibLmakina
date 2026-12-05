import { describe, expect, it } from 'vitest'
import { addDays, dayKey, mondayOf, reassignedTechnicians, rescheduledStart, startOfDayInstant, wallTime, weekDays } from './planning'

describe('planning hebdomadaire', () => {
  it('trouve le lundi de la semaine, y compris un dimanche', () => {
    expect(mondayOf('2026-12-05')).toBe('2026-11-30') // samedi
    expect(mondayOf('2026-12-06')).toBe('2026-11-30') // dimanche
    expect(mondayOf('2026-11-30')).toBe('2026-11-30')
    expect(weekDays('2026-11-30')).toEqual([
      '2026-11-30', '2026-12-01', '2026-12-02', '2026-12-03', '2026-12-04', '2026-12-05', '2026-12-06',
    ])
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01')
  })

  it("garde l'heure murale de l'usine en changeant de jour (sans coder le décalage de Casablanca)", () => {
    const previous = '2026-12-02T09:30:00Z'
    const moved = rescheduledStart(previous, '2026-12-04')
    expect(dayKey(moved)).toBe('2026-12-04')
    expect(wallTime(moved)).toBe(wallTime(previous))
  })

  it('place à 08:00 un OT qui n’avait pas de date', () => {
    const moved = rescheduledStart(null, '2026-12-04')
    expect(dayKey(moved)).toBe('2026-12-04')
    expect(wallTime(moved)).toBe('08:00')
  })

  it('borne la semaine au début du jour de l’usine', () => {
    expect(dayKey(startOfDayInstant('2026-12-07'))).toBe('2026-12-07')
    expect(wallTime(startOfDayInstant('2026-12-07'))).toBe('00:00')
  })

  it("remplace le technicien de la ligne de départ par celui de la ligne d'arrivée", () => {
    expect(reassignedTechnicians(['a', 'b'], 'a', 'c')).toEqual(['b', 'c'])
    expect(reassignedTechnicians(['a'], 'a', 'a')).toBeUndefined()
    expect(reassignedTechnicians([], null, 'c')).toEqual(['c'])
    expect(reassignedTechnicians(['a', 'b'], 'a', 'b')).toEqual(['b'])
  })
})
