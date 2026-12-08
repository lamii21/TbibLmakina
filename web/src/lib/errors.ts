import type { TFunction } from 'i18next'
import { ApiError } from './http'

/** Minutes d'attente (arrondies au-dessus) annoncées par un 429. */
export function retryAfterMinutes(error: ApiError): number | null {
  const seconds = error.retryAfterSeconds
  return seconds === null ? null : Math.max(1, Math.ceil(seconds / 60))
}

/**
 * Message traduit pour une erreur API (clé errors.<CODE>), avec repli générique. Une
 * précondition non remplie est détaillée par son motif (errors.reasons.<REASON>), et un 429
 * annonce le délai d'attente en minutes.
 */
export function errorMessage(error: unknown, t: TFunction): string {
  if (!(error instanceof ApiError)) {
    return t('errors.network')
  }
  // 502/503/504 sans corps RFC 9457 : nginx répond mais l'API est arrêtée ou redémarre
  // (démarrage, demo-reset). Ce n'est pas un problème de réseau côté utilisateur.
  if ([502, 503, 504].includes(error.status) && error.code === `HTTP_${error.status}`) {
    return t('errors.SERVER_UNAVAILABLE')
  }
  const generic = t(`errors.${error.code}`, { defaultValue: t('errors.generic') })
  if (error.reason) {
    return t(`errors.reasons.${error.reason}`, { defaultValue: generic })
  }
  const minutes = retryAfterMinutes(error)
  if (minutes !== null) {
    return t(`errors.${error.code}`, { count: minutes, defaultValue: t('errors.generic') })
  }
  return generic
}

/** Message de l'échec de connexion par PIN, sans révéler si le matricule existe (ADR 0008). */
export function pinLoginError(error: unknown, t: TFunction, now = Date.now()): string {
  if (error instanceof ApiError) {
    if (error.code === 'TOO_MANY_ATTEMPTS') {
      return t('portal.errors.tooManyAttempts', { count: retryAfterMinutes(error) ?? 10 })
    }
    if (error.code === 'ACCOUNT_LOCKED') {
      const until = Date.parse(String(error.details.lockedUntil ?? ''))
      const minutes = Number.isFinite(until) ? Math.max(1, Math.ceil((until - now) / 60_000)) : 15
      return t('portal.errors.locked', { count: minutes })
    }
    if (error.code === 'INVALID_CREDENTIALS' || error.code === 'VALIDATION_FAILED') {
      return t('portal.errors.invalid')
    }
  }
  return errorMessage(error, t)
}
