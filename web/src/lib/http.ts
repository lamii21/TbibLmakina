/**
 * Client HTTP de l'API.
 *
 * Sécurité du jeton (ENF-20) :
 * - l'access token (15 min) est gardé UNIQUEMENT en mémoire : jamais dans localStorage ni
 *   sessionStorage, donc inaccessible à un script injecté qui lirait le stockage ;
 * - le refresh token (7 j) est un cookie HttpOnly, Secure, SameSite=Strict posé par l'API sur
 *   /api/auth : JavaScript ne peut pas le lire ;
 * - au rechargement de la page, la session est restaurée par POST /api/auth/refresh.
 */

const API_BASE_URL = import.meta.env.VITE_API_URL ?? ''

export interface FieldError {
  field: string
  message: string
  constraint: string
}

/** Erreur API au format RFC 9457 (champ `code` stable, traduit dans l'interface). */
export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly errors: FieldError[]

  constructor(status: number, code: string, message: string, errors: FieldError[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.errors = errors
  }
}

export interface TokenResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  accessTokenExpiresAt: string
}

let accessToken: string | null = null
let refreshInFlight: Promise<string | null> | null = null
const sessionExpiredListeners = new Set<() => void>()

export const tokenStore = {
  get: () => accessToken,
  set: (token: string | null) => {
    accessToken = token
  },
}

/** Abonnement à l'expiration de session (refresh impossible) ; renvoie la fonction de désabonnement. */
export function onSessionExpired(listener: () => void): () => void {
  sessionExpiredListeners.add(listener)
  return () => sessionExpiredListeners.delete(listener)
}

/**
 * Renouvelle l'access token via le cookie de refresh. Un seul appel à la fois : les requêtes
 * qui échouent en même temps attendent le même renouvellement (le refresh token tourne à
 * chaque usage, deux appels parallèles déclencheraient la détection de réutilisation).
 */
export function refreshAccessToken(): Promise<string | null> {
  refreshInFlight ??= (async () => {
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        headers: { Accept: 'application/json' },
      })
      if (!response.ok) {
        tokenStore.set(null)
        return null
      }
      const body = (await response.json()) as TokenResponse
      tokenStore.set(body.accessToken)
      return body.accessToken
    } catch {
      tokenStore.set(null)
      return null
    } finally {
      refreshInFlight = null
    }
  })()
  return refreshInFlight
}

export interface RequestOptions extends Omit<RequestInit, 'body'> {
  json?: unknown
  /** Paramètres de requête ; les valeurs vides sont ignorées. */
  query?: Record<string, string | number | boolean | null | undefined>
}

export async function apiFetch<T>(path: string, options: RequestOptions = {}, allowRefresh = true): Promise<T> {
  const { json, query, headers, ...init } = options
  const finalHeaders = new Headers(headers)
  finalHeaders.set('Accept', 'application/json')
  if (json !== undefined) {
    finalHeaders.set('Content-Type', 'application/json')
  }
  const token = tokenStore.get()
  if (token) {
    finalHeaders.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(`${API_BASE_URL}${path}${toQueryString(query)}`, {
    ...init,
    headers: finalHeaders,
    credentials: 'include',
    body: json === undefined ? undefined : JSON.stringify(json),
  })

  if (response.status === 401 && allowRefresh && !path.startsWith('/api/auth/')) {
    const renewed = await refreshAccessToken()
    if (renewed) {
      return apiFetch<T>(path, options, false)
    }
    sessionExpiredListeners.forEach((listener) => listener())
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function toApiError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as { code?: string; detail?: string; errors?: FieldError[] }
    return new ApiError(response.status, body.code ?? `HTTP_${response.status}`, body.detail ?? response.statusText,
      body.errors ?? [])
  } catch {
    return new ApiError(response.status, `HTTP_${response.status}`, response.statusText)
  }
}

function toQueryString(query: RequestOptions['query']): string {
  if (!query) {
    return ''
  }
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== null && value !== '') {
      params.append(key, String(value))
    }
  }
  const text = params.toString()
  return text ? `?${text}` : ''
}
