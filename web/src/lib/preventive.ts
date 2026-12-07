import type { TFunction } from 'i18next'
import type { StatusTone } from '@/components/StatusBadge'
import { formatNumber } from './format'
import { addDays } from './planning'
import type { PlanDetail, PlanSchedule, PlanSummary, Priority, TaskType, TriggerType, IntervalUnit } from './types'
import type { PlanPayload } from './endpoints'

/**
 * Règles d'affichage et de saisie du préventif (EF-20 à EF-24). L'échéance elle-même est
 * calculée par l'API (PreventiveSchedule) : le web ne fait que la présenter.
 */

/** « Tous les 3 mois », « Toutes les 500 h », ou les deux pour un plan mixte (le premier atteint). */
export function intervalLabel(
  plan: Pick<PlanSummary, 'triggerType' | 'intervalValue' | 'intervalUnit' | 'meterInterval' | 'meter'>,
  t: TFunction,
  language?: string,
): string {
  const calendar =
    plan.intervalValue && plan.intervalUnit
      ? t(`preventive.every.${plan.intervalUnit}`, { count: plan.intervalValue })
      : ''
  const meter =
    plan.meterInterval && plan.meter
      ? t('preventive.everyMeter', { value: formatNumber(plan.meterInterval, language), unit: plan.meter.unit })
      : ''
  if (plan.triggerType === 'CALENDAR') return calendar
  if (plan.triggerType === 'METER') return meter
  // « Tous les 6 mois ou toutes les 2 000 h » : la seconde moitié reprend en minuscule.
  const meterLower = meter.charAt(0).toLocaleLowerCase(language) + meter.slice(1)
  return t('preventive.firstReached', { calendar, meter: meterLower })
}

export type DueState = 'overdue' | 'due' | 'soon' | 'ok' | 'inactive'

/** Fenêtre « bientôt » : échéance dans les 7 prochains jours. */
export const SOON_DAYS = 7

/** État d'échéance d'un plan, pour le badge (rouge en retard, orange à générer, bleu bientôt). */
export function dueState(plan: Pick<PlanSummary, 'active' | 'schedule'>, today: string): DueState {
  if (!plan.active) return 'inactive'
  const s = plan.schedule
  if (s.overdue) return 'overdue'
  if (s.dueNow) return 'due'
  if (s.effectiveDueDate && s.effectiveDueDate <= addDays(today, SOON_DAYS)) return 'soon'
  return 'ok'
}

export const DUE_STATE_TONES: Record<DueState, StatusTone> = {
  overdue: 'danger',
  due: 'warning',
  soon: 'info',
  ok: 'success',
  inactive: 'neutral',
}

/** Texte du retard : « en retard de 3 jours », « en retard de 12 h », ou les deux. */
export function overdueLabel(schedule: PlanSchedule, unit: string | undefined, t: TFunction, language?: string): string {
  const parts: string[] = []
  if (schedule.overdueDays > 0) parts.push(t('preventive.overdueDays', { count: schedule.overdueDays }))
  if (schedule.overdueMeterUnits && schedule.overdueMeterUnits > 0 && unit) {
    parts.push(t('preventive.overdueMeter', { value: formatNumber(schedule.overdueMeterUnits, language, 1), unit }))
  }
  return parts.join(t('common.listSeparator'))
}

export function usesCalendar(trigger: TriggerType) {
  return trigger === 'CALENDAR' || trigger === 'MIXED'
}

export function usesMeter(trigger: TriggerType) {
  return trigger === 'METER' || trigger === 'MIXED'
}

// ---- Formulaire ----

export interface RoutineStep {
  /** Clé stable de la ligne (id de l'étape existante, ou id client d'une nouvelle étape). */
  key: string
  id?: string
  type: TaskType
  label: string
  unit: string
  minValue: string
  maxValue: string
}

export interface PlanFormValues {
  equipmentId: string
  name: string
  description: string
  triggerType: TriggerType
  intervalValue: string
  intervalUnit: IntervalUnit
  meterId: string
  meterInterval: string
  leadTimeDays: string
  priority: Priority
  estimatedMinutes: string
  requiredSkills: string
  defaultTechnicianId: string
  startDate: string
  meterStartValue: string
  active: boolean
  tasks: RoutineStep[]
}

export function emptyPlanForm(equipmentId = '', today = ''): PlanFormValues {
  return {
    equipmentId,
    name: '',
    description: '',
    triggerType: 'CALENDAR',
    intervalValue: '1',
    intervalUnit: 'MONTH',
    meterId: '',
    meterInterval: '',
    leadTimeDays: '7',
    priority: 'MEDIUM',
    estimatedMinutes: '',
    requiredSkills: '',
    defaultTechnicianId: '',
    startDate: today,
    meterStartValue: '',
    active: true,
    tasks: [],
  }
}

const str = (value: number | null | undefined) => (value === null || value === undefined ? '' : String(value))

export function planToForm(detail: PlanDetail): PlanFormValues {
  const s = detail.summary
  return {
    equipmentId: s.equipment.id,
    name: s.name,
    description: detail.description ?? '',
    triggerType: s.triggerType,
    intervalValue: str(s.intervalValue) || '1',
    intervalUnit: s.intervalUnit ?? 'MONTH',
    meterId: s.meter?.id ?? '',
    meterInterval: str(s.meterInterval),
    leadTimeDays: String(s.leadTimeDays),
    priority: s.priority,
    estimatedMinutes: str(s.estimatedMinutes),
    requiredSkills: detail.requiredSkills.join(', '),
    defaultTechnicianId: s.defaultTechnician?.id ?? '',
    startDate: detail.startDate,
    meterStartValue: str(detail.meterStartValue),
    active: s.active,
    tasks: detail.tasks.map((task) => ({
      key: task.id,
      id: task.id,
      type: task.type,
      label: task.label,
      unit: task.unit ?? '',
      minValue: str(task.minValue),
      maxValue: str(task.maxValue),
    })),
  }
}

/** Nombre saisi (virgule décimale acceptée) ; null si vide, NaN si invalide. */
export function parseDecimal(value: string): number | null {
  const trimmed = value.trim().replace(',', '.')
  if (trimmed === '') return null
  return /^-?\d+(\.\d+)?$/.test(trimmed) ? Number(trimmed) : Number.NaN
}

export type PlanFormErrors = Partial<Record<string, string>>

/** Contrôles du formulaire (clés i18n) ; l'API refait les mêmes et renvoie errors[] sinon. */
export function validatePlanForm(values: PlanFormValues): PlanFormErrors {
  const errors: PlanFormErrors = {}
  const positiveInt = (raw: string) => /^\d+$/.test(raw.trim()) && Number(raw) > 0
  if (!values.equipmentId) errors.equipmentId = 'preventive.errors.required'
  if (!values.name.trim()) errors.name = 'preventive.errors.required'
  if (usesCalendar(values.triggerType) && !positiveInt(values.intervalValue)) {
    errors.intervalValue = 'preventive.errors.positive'
  }
  if (usesMeter(values.triggerType)) {
    if (!values.meterId) errors.meterId = 'preventive.errors.meterRequired'
    const interval = parseDecimal(values.meterInterval)
    if (interval === null || Number.isNaN(interval) || interval <= 0) errors.meterInterval = 'preventive.errors.positive'
    const start = parseDecimal(values.meterStartValue)
    if (start !== null && (Number.isNaN(start) || start < 0)) errors.meterStartValue = 'preventive.errors.number'
  }
  if (!/^\d+$/.test(values.leadTimeDays.trim()) || Number(values.leadTimeDays) > 365) {
    errors.leadTimeDays = 'preventive.errors.leadTime'
  }
  if (values.estimatedMinutes.trim() && !positiveInt(values.estimatedMinutes)) {
    errors.estimatedMinutes = 'preventive.errors.positive'
  }
  values.tasks.forEach((task, index) => {
    if (!task.label.trim()) errors[`tasks.${index}.label`] = 'preventive.errors.required'
    if (task.type !== 'MEASURE') return
    const min = parseDecimal(task.minValue)
    const max = parseDecimal(task.maxValue)
    if (Number.isNaN(min)) errors[`tasks.${index}.minValue`] = 'preventive.errors.number'
    if (Number.isNaN(max)) errors[`tasks.${index}.maxValue`] = 'preventive.errors.number'
    if (min !== null && max !== null && !Number.isNaN(min) && !Number.isNaN(max) && min > max) {
      errors[`tasks.${index}.minValue`] = 'preventive.errors.range'
    }
  })
  return errors
}

export function formToPayload(values: PlanFormValues, version?: number): PlanPayload {
  const calendar = usesCalendar(values.triggerType)
  const meter = usesMeter(values.triggerType)
  return {
    equipmentId: values.equipmentId,
    name: values.name.trim(),
    description: values.description.trim() || null,
    triggerType: values.triggerType,
    intervalValue: calendar ? Number(values.intervalValue) : null,
    intervalUnit: calendar ? values.intervalUnit : null,
    meterId: meter ? values.meterId : null,
    meterInterval: meter ? parseDecimal(values.meterInterval) : null,
    leadTimeDays: Number(values.leadTimeDays),
    priority: values.priority,
    estimatedMinutes: values.estimatedMinutes.trim() ? Number(values.estimatedMinutes) : null,
    requiredSkills: values.requiredSkills
      .split(',')
      .map((skill) => skill.trim())
      .filter(Boolean),
    defaultTechnicianId: values.defaultTechnicianId || null,
    startDate: values.startDate || null,
    meterStartValue: meter ? parseDecimal(values.meterStartValue) : null,
    active: values.active,
    // L'ordre de la liste est la position de l'étape : l'API renumérote (positions à partir de 0).
    tasks: values.tasks.map((task) => ({
      id: task.id,
      type: task.type,
      label: task.label.trim(),
      unit: task.type === 'MEASURE' ? task.unit.trim() || null : null,
      minValue: task.type === 'MEASURE' ? parseDecimal(task.minValue) : null,
      maxValue: task.type === 'MEASURE' ? parseDecimal(task.maxValue) : null,
    })),
    version,
  }
}

/** Déplace un élément d'une liste (glisser-déposer ou boutons monter / descendre). */
export function moveItem<T>(list: T[], from: number, to: number): T[] {
  if (from === to || from < 0 || to < 0 || from >= list.length || to >= list.length) return list
  const next = [...list]
  const [item] = next.splice(from, 1)
  next.splice(to, 0, item!)
  return next
}

// ---- Calendrier de charge (EF-24) ----

/** Premier jour du mois (AAAA-MM-01) qui contient ce jour. */
export function monthStart(day: string): string {
  return `${day.slice(0, 7)}-01`
}

export function addMonths(month: string, months: number): string {
  const [y, m] = month.split('-').map(Number)
  const date = new Date(Date.UTC(y!, m! - 1 + months, 1))
  return date.toISOString().slice(0, 10)
}

/** Dernier jour du mois. */
export function monthEnd(month: string): string {
  return addDays(addMonths(month, 1), -1)
}

/**
 * Grille d'un mois en semaines ISO (lundi en premier) ; les cases hors du mois valent null.
 */
export function monthGrid(month: string): (string | null)[][] {
  const first = monthStart(month)
  const last = monthEnd(first)
  const [y, m] = first.split('-').map(Number)
  const weekday = new Date(Date.UTC(y!, m! - 1, 1)).getUTCDay() // 0 = dimanche
  const leading = weekday === 0 ? 6 : weekday - 1
  const cells: (string | null)[] = Array.from({ length: leading }, () => null)
  for (let day = first; day <= last; day = addDays(day, 1)) cells.push(day)
  while (cells.length % 7 !== 0) cells.push(null)
  const weeks: (string | null)[][] = []
  for (let i = 0; i < cells.length; i += 7) weeks.push(cells.slice(i, i + 7))
  return weeks
}

/** Intensité (0 à 3) d'une journée selon sa charge en minutes, pour la carte de chaleur. */
export function loadLevel(plannedMinutes: number, occurrences: number): 0 | 1 | 2 | 3 {
  if (occurrences === 0) return 0
  if (plannedMinutes >= 8 * 60) return 3
  if (plannedMinutes >= 4 * 60) return 2
  return 1
}
