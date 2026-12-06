/**
 * Formats d'affichage. Règle (docs/CONTRIBUTING.md) : l'API stocke et renvoie des instants UTC (ISO 8601),
 * l'interface les affiche TOUJOURS dans le fuseau de l'organisation, Africa/Casablanca, quel que
 * soit le fuseau du poste (un PC réglé en UTC ou à Paris affiche la même heure qu'à l'usine).
 * Les dates calendaires sans heure (mise en service, garantie) ne subissent aucun décalage.
 */

/** Fuseau de l'organisation (organization.timezone ; une seule PME en phase 2). */
export const APP_TIME_ZONE = 'Africa/Casablanca'

const DATE_ONLY = /^\d{4}-\d{2}-\d{2}$/

export function intlLocale(language: string | undefined): string {
  return language === 'ar' ? 'ar-MA' : language === 'en' ? 'en-GB' : 'fr-MA'
}

export function formatDate(value: string | null | undefined, language?: string, timeZone = APP_TIME_ZONE): string {
  if (!value) return ''
  // « 2020-01-15 » est une date de calendrier : affichée telle quelle, sans conversion de fuseau.
  const zone = DATE_ONLY.test(value) ? 'UTC' : timeZone
  return new Intl.DateTimeFormat(intlLocale(language), { dateStyle: 'medium', timeZone: zone }).format(new Date(value))
}

export function formatDateTime(value: string | null | undefined, language?: string, timeZone = APP_TIME_ZONE): string {
  if (!value) return ''
  return new Intl.DateTimeFormat(intlLocale(language), { dateStyle: 'short', timeStyle: 'short', timeZone }).format(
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

/** Composantes date/heure d'un instant dans un fuseau donné. */
function zonedParts(date: Date, timeZone: string) {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    hourCycle: 'h23',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  }).formatToParts(date)
  const get = (type: string) => Number(parts.find((p) => p.type === type)?.value)
  return { year: get('year'), month: get('month'), day: get('day'), hour: get('hour'), minute: get('minute'), second: get('second') }
}

/** Décalage (ms) du fuseau par rapport à UTC à cet instant. */
function offsetMs(date: Date, timeZone: string): number {
  const p = zonedParts(date, timeZone)
  return Date.UTC(p.year, p.month - 1, p.day, p.hour, p.minute, p.second) - Math.floor(date.getTime() / 1000) * 1000
}

/** Valeur d'un champ <input type="datetime-local"> : l'heure murale de l'usine (APP_TIME_ZONE). */
export function toDateTimeLocalValue(date: Date, timeZone = APP_TIME_ZONE): string {
  const p = zonedParts(date, timeZone)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${p.year}-${pad(p.month)}-${pad(p.day)}T${pad(p.hour)}:${pad(p.minute)}`
}

/** Instant UTC (ISO 8601) d'une heure murale saisie dans un champ datetime-local (APP_TIME_ZONE). */
export function fromDateTimeLocalValue(value: string, timeZone = APP_TIME_ZONE): string {
  const [datePart, timePart = '00:00'] = value.split('T')
  const [year, month, day] = datePart!.split('-').map(Number)
  const [hour, minute] = timePart.split(':').map(Number)
  const wall = Date.UTC(year!, month! - 1, day!, hour!, minute!)
  // Deux passes : le décalage peut différer de part et d'autre d'un changement d'heure.
  let instant = wall - offsetMs(new Date(wall), timeZone)
  instant = wall - offsetMs(new Date(instant), timeZone)
  return new Date(instant).toISOString()
}
