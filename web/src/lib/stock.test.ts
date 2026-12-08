import { describe, expect, it } from 'vitest'
import { part } from '@/test/fixtures'
import {
  canSeeCosts,
  formatQuantity,
  inventoryGap,
  parseDecimal,
  partLocation,
  reorderFormulas,
  signedQuantity,
  stockLevel,
} from './stock'
import type { Permission, ReorderPoint } from './types'

describe('stock (ADR 0013)', () => {
  it("classe le niveau d'une pièce : rupture, sous le seuil, bas, normal", () => {
    expect(stockLevel(part({ belowMinimum: true, quantityAvailable: 0 }))).toBe('OUT')
    expect(stockLevel(part({ belowMinimum: true, quantityAvailable: 2 }))).toBe('BELOW')
    // seuil 3 + sécurité 1 = 4 : 3,5 disponibles est « bas » sans être une alerte.
    expect(stockLevel(part({ quantityAvailable: 3.5 }))).toBe('LOW')
    expect(stockLevel(part({ quantityAvailable: 4 }))).toBe('OK')
    expect(stockLevel(part({ minStock: 0, safetyStock: 0, quantityAvailable: 0 }))).toBe('OK')
  })

  it("calcule l'écart d'inventaire (compté − physique), virgule acceptée", () => {
    expect(inventoryGap('3', 4)).toBe(-1)
    expect(inventoryGap('4,5', 4)).toBe(0.5)
    expect(inventoryGap('4', 4)).toBe(0)
    expect(inventoryGap('', 4)).toBeNull()
    expect(inventoryGap('-1', 4)).toBeNull()
    expect(inventoryGap('abc', 4)).toBeNull()
  })

  it('lit un décimal saisi', () => {
    expect(parseDecimal('12,75')).toBe(12.75)
    expect(parseDecimal(' 3 ')).toBe(3)
    expect(parseDecimal('')).toBeNull()
    expect(parseDecimal('x')).toBeNull()
  })

  it('formate quantités signées et emplacement', () => {
    expect(signedQuantity(5, 'fr')).toBe('+5')
    expect(signedQuantity(-2, 'fr')).toBe('−2')
    expect(signedQuantity(0, 'fr')).toBe('0')
    expect(formatQuantity(12.5, 'L', 'fr')).toBe('12,5 L')
    expect(formatQuantity(null, 'L', 'fr')).toBe('—')
    // En arabe, la quantité reste « 2 u » au milieu d'un texte RTL.
    expect(formatQuantity(2, 'u', 'ar')).toBe('⁦2 u⁩')
    expect(partLocation(part())).toBe('MAG-CAS · B · 07')
    expect(partLocation(part({ warehouse: null, aisle: null, bin: ' ' }))).toBe('—')
  })

  it('montre les coûts avec KPI_READ_ALL ou KPI_READ_STOCK seulement', () => {
    const has = (granted: Permission[]) => (...p: Permission[]) => p.some((x) => granted.includes(x))
    expect(canSeeCosts(has(['KPI_READ_STOCK']))).toBe(true)
    expect(canSeeCosts(has(['KPI_READ_ALL']))).toBe(true)
    expect(canSeeCosts(has(['KPI_READ_OWN', 'STOCK_READ']))).toBe(false)
  })

  it('écrit la formule du point de commande avec les valeurs de l’API (EI-14)', () => {
    const r = {
      averageDailyConsumption: 0.0889, leadTimeDays: 10, safetyStock: 1, reorderPoint: 1.889, orderCycleDays: 30,
      quantityAvailable: 2, suggestedQuantity: 3,
    } as ReorderPoint
    expect(reorderFormulas(r, 'fr')).toEqual({
      reorderPoint: '0,0889 × 10 + 1 = 1,89',
      suggested: '⌈1,89 + 0,0889 × 30 − 2⌉ = 3',
    })
  })
})
