import { fromDateTimeLocalValue, toDateTimeLocalValue } from './format'

/**
 * Calculs du planning hebdomadaire. Les jours sont ceux de l'usine (APP_TIME_ZONE), quel que
 * soit le fuseau du poste : une date « AAAA-MM-JJ » désigne un jour calendaire à Casablanca.
 */

/** Jour calendaire (AAAA-MM-JJ) d'un instant, dans le fuseau de l'usine. */
export function dayKey(instant: string | Date): string {
  return toDateTimeLocalValue(typeof instant === 'string' ? new Date(instant) : instant).slice(0, 10)
}

/** Heure murale (HH:mm) d'un instant dans le fuseau de l'usine. */
export function wallTime(instant: string): string {
  return toDateTimeLocalValue(new Date(instant)).slice(11, 16)
}

export function addDays(day: string, days: number): string {
  const [y, m, d] = day.split('-').map(Number)
  const date = new Date(Date.UTC(y!, m! - 1, d! + days))
  return date.toISOString().slice(0, 10)
}

/** Lundi de la semaine qui contient ce jour (semaine ISO). */
export function mondayOf(day: string): string {
  const [y, m, d] = day.split('-').map(Number)
  const weekday = new Date(Date.UTC(y!, m! - 1, d!)).getUTCDay() // 0 = dimanche
  return addDays(day, weekday === 0 ? -6 : 1 - weekday)
}

export function weekDays(monday: string): string[] {
  return Array.from({ length: 7 }, (_, i) => addDays(monday, i))
}

/** Instant UTC du début de ce jour à Casablanca (bornes des requêtes plannedFrom / plannedTo). */
export function startOfDayInstant(day: string): string {
  return fromDateTimeLocalValue(`${day}T00:00`)
}

export const DEFAULT_START_TIME = '08:00'

/**
 * Nouvelle date prévue après un glisser-déposer : même heure murale sur le jour cible, ou 08:00
 * pour un OT qui n'avait pas de date.
 */
export function rescheduledStart(previous: string | null, targetDay: string): string {
  const time = previous ? wallTime(previous) : DEFAULT_START_TIME
  return fromDateTimeLocalValue(`${targetDay}T${time}`)
}

/**
 * Techniciens après un déplacement vers la ligne d'un technicien : celui de la ligne de départ
 * (null pour un OT non planifié) est remplacé par celui de la ligne d'arrivée, les autres restent.
 * Renvoie undefined si les affectations ne changent pas.
 */
export function reassignedTechnicians(current: string[], fromTechnician: string | null,
  toTechnician: string): string[] | undefined {
  const next = [...new Set([...current.filter((id) => id !== fromTechnician), toTechnician])]
  const unchanged = next.length === current.length && next.every((id) => current.includes(id))
  return unchanged ? undefined : next
}
