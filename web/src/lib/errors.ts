import type { TFunction } from 'i18next'
import { ApiError } from './http'

/** Message traduit pour une erreur API (clé errors.<CODE>), avec repli générique. */
export function errorMessage(error: unknown, t: TFunction): string {
  if (error instanceof ApiError) {
    return t(`errors.${error.code}`, { defaultValue: t('errors.generic') })
  }
  return t('errors.network')
}
