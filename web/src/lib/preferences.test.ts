import { afterEach, describe, expect, it, vi } from 'vitest'
import { readBooleanPreference, writeBooleanPreference } from './preferences'

afterEach(() => {
  vi.restoreAllMocks()
  window.localStorage.clear()
})

describe('préférences booléennes', () => {
  it('retombe sur la valeur par défaut puis relit la valeur mémorisée', () => {
    expect(readBooleanPreference('k', false)).toBe(false)
    writeBooleanPreference('k', true)
    expect(readBooleanPreference('k', false)).toBe(true)
    writeBooleanPreference('k', false)
    expect(readBooleanPreference('k', true)).toBe(false)
  })

  it('ignore un localStorage indisponible', () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('denied', 'SecurityError')
    })
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('full', 'QuotaExceededError')
    })
    expect(readBooleanPreference('k', true)).toBe(true)
    expect(() => writeBooleanPreference('k', false)).not.toThrow()
  })
})
