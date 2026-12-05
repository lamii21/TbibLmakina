import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { errorMessage, pinLoginError } from './errors'
import { ApiError, apiFetch } from './http'

describe('erreurs API', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('conserve les propriétés RFC 9457 et le délai Retry-After', async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(new Response(
      JSON.stringify({ code: 'TOO_MANY_ATTEMPTS', detail: 'Too many', retryAfterSeconds: 130 }),
      { status: 429, headers: { 'Content-Type': 'application/problem+json', 'Retry-After': '130' } },
    ))))
    const error = await apiFetch('/api/auth/pin-login', { method: 'POST' }).catch((e: unknown) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect((error as ApiError).retryAfterSeconds).toBe(130)
  })

  it('affiche « Trop d’essais, réessayez dans X minutes » sur le portail, en français et en arabe', async () => {
    const error = new ApiError(429, 'TOO_MANY_ATTEMPTS', 'Too many', [], { retryAfterSeconds: 130 })
    expect(pinLoginError(error, i18n.t)).toBe("Trop d'essais, réessayez dans 3 minutes.")
    await i18n.changeLanguage('ar')
    expect(pinLoginError(error, i18n.t)).toBe('محاولات كثيرة جدًا، أعد المحاولة بعد 3 دقائق.')
  })

  it('ne révèle pas si le matricule existe', () => {
    expect(pinLoginError(new ApiError(401, 'INVALID_CREDENTIALS', 'x'), i18n.t)).toBe('Matricule ou PIN incorrect.')
  })

  it('calcule la durée restante d’un verrouillage', () => {
    const now = Date.parse('2026-12-05T10:00:00Z')
    const error = new ApiError(423, 'ACCOUNT_LOCKED', 'x', [], { lockedUntil: '2026-12-05T10:14:10Z' })
    expect(pinLoginError(error, i18n.t, now)).toContain('15 minutes')
  })

  it("détaille le motif d'une précondition de transition", () => {
    const error = new ApiError(422, 'TRANSITION_PRECONDITION_FAILED', 'x', [], { reason: 'LABOR_REQUIRED' })
    expect(errorMessage(error, i18n.t)).toBe('Saisissez le temps passé avant de terminer.')
  })
})
