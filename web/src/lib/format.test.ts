import { describe, expect, it } from 'vitest'
import {
  APP_TIME_ZONE,
  formatDate,
  formatDateTime,
  fromDateTimeLocalValue,
  toDateTimeLocalValue,
} from './format'

// Décalage fixe (UTC+1, signe POSIX inversé) : les tests ne dépendent pas de la version de la
// base tz du moteur JavaScript, dont les règles pour Casablanca évoluent.
const UTC_PLUS_1 = 'Etc/GMT-1'

describe('format (fuseaux)', () => {
  it("affiche les instants dans le fuseau de l'organisation par défaut", () => {
    expect(APP_TIME_ZONE).toBe('Africa/Casablanca')
    const instant = '2026-11-30T23:30:00Z'
    expect(formatDateTime(instant, 'fr')).toBe(formatDateTime(instant, 'fr', APP_TIME_ZONE))
  })

  it("convertit l'instant UTC vers l'heure de l'usine, quel que soit le fuseau du poste", () => {
    expect(formatDateTime('2026-11-30T23:30:00Z', 'fr', UTC_PLUS_1)).toBe('01/12/2026 00:30')
    expect(formatDateTime('2026-11-30T23:30:00Z', 'fr', 'UTC')).toBe('30/11/2026 23:30')
  })

  it("n'applique aucun décalage à une date calendaire", () => {
    expect(formatDate('2020-01-15', 'fr', 'Etc/GMT+12')).toBe(formatDate('2020-01-15', 'fr', 'Etc/GMT-14'))
    expect(formatDate('2020-01-15', 'fr')).toContain('15')
  })

  it('aller-retour heure murale ↔ instant UTC pour un champ datetime-local', () => {
    expect(fromDateTimeLocalValue('2026-11-30T08:00', UTC_PLUS_1)).toBe('2026-11-30T07:00:00.000Z')
    expect(toDateTimeLocalValue(new Date('2026-11-30T07:00:00Z'), UTC_PLUS_1)).toBe('2026-11-30T08:00')
    expect(fromDateTimeLocalValue('2026-11-30T08:00', 'UTC')).toBe('2026-11-30T08:00:00.000Z')
  })

  it('gère un changement d’heure (Europe/Paris, fin octobre)', () => {
    // 2026-10-25 : passage de UTC+2 à UTC+1 à 03:00 heure locale.
    expect(fromDateTimeLocalValue('2026-10-24T12:00', 'Europe/Paris')).toBe('2026-10-24T10:00:00.000Z')
    expect(fromDateTimeLocalValue('2026-10-26T12:00', 'Europe/Paris')).toBe('2026-10-26T11:00:00.000Z')
  })
})
