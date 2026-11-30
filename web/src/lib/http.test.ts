import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { jsonResponse } from '@/test/utils'
import { ApiError, apiFetch, onSessionExpired, refreshAccessToken, tokenStore } from './http'

describe('apiFetch', () => {
  beforeEach(() => tokenStore.set('old-token'))
  afterEach(() => {
    vi.unstubAllGlobals()
    tokenStore.set(null)
  })

  it("ajoute l'access token et renouvelle une seule fois sur 401", async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ code: 'AUTHENTICATION_REQUIRED' }, 401))
      .mockResolvedValueOnce(jsonResponse({ accessToken: 'new-token' }))
      .mockResolvedValueOnce(jsonResponse({ ok: true }))
    vi.stubGlobal('fetch', fetchMock)

    await expect(apiFetch('/api/sites')).resolves.toEqual({ ok: true })

    expect(new Headers(fetchMock.mock.calls[0]![1].headers).get('Authorization')).toBe('Bearer old-token')
    expect(fetchMock.mock.calls[1]![0]).toBe('/api/auth/refresh')
    expect(new Headers(fetchMock.mock.calls[2]![1].headers).get('Authorization')).toBe('Bearer new-token')
  })

  it('partage un seul refresh entre requêtes simultanées', async () => {
    let resolveRefresh: (r: Response) => void = () => {}
    const fetchMock = vi.fn().mockReturnValue(new Promise<Response>((resolve) => (resolveRefresh = resolve)))
    vi.stubGlobal('fetch', fetchMock)

    const first = refreshAccessToken()
    const second = refreshAccessToken()
    resolveRefresh(jsonResponse({ accessToken: 'shared' }))

    await expect(Promise.all([first, second])).resolves.toEqual(['shared', 'shared'])
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })

  it('signale la fin de session si le refresh échoue', async () => {
    const listener = vi.fn()
    const unsubscribe = onSessionExpired(listener)
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValueOnce(jsonResponse({ code: 'AUTHENTICATION_REQUIRED' }, 401))
        .mockResolvedValueOnce(jsonResponse({ code: 'REFRESH_TOKEN_EXPIRED' }, 401)),
    )

    await expect(apiFetch('/api/sites')).rejects.toBeInstanceOf(ApiError)
    expect(listener).toHaveBeenCalledOnce()
    expect(tokenStore.get()).toBeNull()
    unsubscribe()
  })

  it("convertit le format d'erreur RFC 9457 en ApiError", async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse({ code: 'VALIDATION_FAILED', detail: 'bad', errors: [{ field: 'email', message: 'x', constraint: 'Email' }] }, 400),
      ),
    )

    const error = await apiFetch('/api/admin/users').catch((e: unknown) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 400, code: 'VALIDATION_FAILED', errors: [{ field: 'email' }] })
  })
})
