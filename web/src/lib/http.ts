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
  /** Numéro de ligne (import CSV de relevés). */
  line?: number
  field: string
  message: string
  constraint: string
}

/** Erreur API au format RFC 9457 (champ `code` stable, traduit dans l'interface). */
export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly errors: FieldError[]
  /** Propriétés supplémentaires du problème RFC 9457 (reason, lockedUntil, retryAfterSeconds...). */
  readonly details: Record<string, unknown>

  constructor(status: number, code: string, message: string, errors: FieldError[] = [],
    details: Record<string, unknown> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.errors = errors
    this.details = details
  }

  /** Délai d'attente annoncé par un 429 (en-tête Retry-After ou propriété retryAfterSeconds). */
  get retryAfterSeconds(): number | null {
    const value = Number(this.details.retryAfterSeconds)
    return Number.isFinite(value) && value > 0 ? value : null
  }

  /** Motif d'une précondition non remplie (422 TRANSITION_PRECONDITION_FAILED). */
  get reason(): string | null {
    return typeof this.details.reason === 'string' ? this.details.reason : null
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
  /** Corps multipart (envoi de fichiers) ; le navigateur fixe lui-même le Content-Type. */
  form?: FormData
  /** Paramètres de requête ; les valeurs vides sont ignorées. */
  query?: Record<string, string | number | boolean | null | undefined>
}

/**
 * Requête authentifiée : ajoute le jeton, renouvelle la session une fois sur 401, puis
 * transforme une réponse en erreur RFC 9457 en {@link ApiError}.
 */
async function request(path: string, options: RequestOptions, accept: string, allowRefresh = true): Promise<Response> {
  const { json, form, query, headers, ...init } = options
  const finalHeaders = new Headers(headers)
  finalHeaders.set('Accept', accept)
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
    body: form ?? (json === undefined ? undefined : JSON.stringify(json)),
  })

  if (response.status === 401 && allowRefresh && !path.startsWith('/api/auth/')) {
    const renewed = await refreshAccessToken()
    if (renewed) {
      return request(path, options, accept, false)
    }
    sessionExpiredListeners.forEach((listener) => listener())
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  return response
}

export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const response = await request(path, options, 'application/json')
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

/** Réponse binaire (PDF, image) : le jeton ne peut pas passer par un simple lien ou une balise img. */
export async function apiFetchBlob(path: string, options: RequestOptions = {}): Promise<Blob> {
  const response = await request(path, options, '*/*')
  return response.blob()
}

async function toApiError(response: Response): Promise<ApiError> {
  const retryHeader = Number(response.headers.get('Retry-After'))
  const fromHeader = Number.isFinite(retryHeader) && retryHeader > 0 ? { retryAfterSeconds: retryHeader } : {}
  try {
    const body = (await response.json()) as Record<string, unknown> & { code?: string; detail?: string; errors?: FieldError[] }
    const { code, detail, errors, ...rest } = body
    return new ApiError(response.status, code ?? `HTTP_${response.status}`, detail ?? response.statusText,
      errors ?? [], { ...fromHeader, ...rest })
  } catch {
    return new ApiError(response.status, `HTTP_${response.status}`, response.statusText, [], fromHeader)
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
