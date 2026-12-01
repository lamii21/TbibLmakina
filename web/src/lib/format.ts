/** Formats d'affichage selon la langue de l'interface (fr-MA ou ar-MA, chiffres latins). */

export function intlLocale(language: string | undefined): string {
  return language === 'ar' ? 'ar-MA' : language === 'en' ? 'en-GB' : 'fr-MA'
}

export function formatDate(value: string | null | undefined, language?: string): string {
  if (!value) return ''
  return new Intl.DateTimeFormat(intlLocale(language), { dateStyle: 'medium' }).format(new Date(value))
}

export function formatDateTime(value: string | null | undefined, language?: string): string {
  if (!value) return ''
  return new Intl.DateTimeFormat(intlLocale(language), { dateStyle: 'short', timeStyle: 'short' }).format(
    new Date(value),
  )
}

export function formatNumber(value: number | null | undefined, language?: string, maxFractionDigits = 3): string {
  if (value === null || value === undefined) return ''
  return new Intl.NumberFormat(intlLocale(language), {
    maximumFractionDigits: maxFractionDigits,
    numberingSystem: 'latn',
  }).format(value)
}

export function formatMoney(value: number | null | undefined, language?: string): string {
  if (value === null || value === undefined) return ''
  return new Intl.NumberFormat(intlLocale(language), {
    style: 'currency',
    currency: 'MAD',
    numberingSystem: 'latn',
  }).format(value)
}

export function formatBytes(bytes: number, language?: string): string {
  const units = ['o', 'Ko', 'Mo', 'Go']
  let value = bytes
  let unit = 0
  while (value >= 1024 && unit < units.length - 1) {
    value /= 1024
    unit++
  }
  return `${formatNumber(value, language, unit === 0 ? 0 : 1)} ${units[unit]}`
}

/** Valeur pour un champ <input type="datetime-local"> (heure locale du navigateur). */
export function toDateTimeLocalValue(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}
