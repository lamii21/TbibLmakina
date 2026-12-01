import { z } from 'zod'
import type { EquipmentPayload } from '@/lib/endpoints'
import { CRITICALITIES, EQUIPMENT_FAMILIES, EQUIPMENT_STATUSES, type Equipment } from '@/lib/types'

/** Validation du formulaire équipement (miroir des contraintes de EquipmentRequest côté API). */
const CODE_PATTERN = /^[A-Za-z0-9_.-]+$/
const optionalText = (max: number) => z.string().trim().max(max, 'validation.tooLong')

export const equipmentSchema = z
  .object({
    code: z.string().trim().min(1, 'validation.required').max(32, 'validation.tooLong')
      .regex(CODE_PATTERN, 'validation.code'),
    name: z.string().trim().min(1, 'validation.required').max(200, 'validation.tooLong'),
    family: z.enum(EQUIPMENT_FAMILIES),
    siteId: z.string().min(1, 'validation.required'),
    areaId: z.string().min(1, 'validation.required'),
    parentId: z.string(),
    brand: optionalText(100),
    model: optionalText(100),
    serialNumber: optionalText(100),
    commissioningDate: z.string(),
    criticality: z.enum(CRITICALITIES),
    status: z.enum(EQUIPMENT_STATUSES),
    productionValuePerHour: z
      .string()
      .trim()
      .refine((v) => v === '' || (/^\d+([.,]\d{1,2})?$/.test(v) && Number(v.replace(',', '.')) < 1e10),
        'validation.amount'),
    supplierId: z.string(),
    warrantyEndDate: z.string(),
  })
  .refine((v) => !v.commissioningDate || !v.warrantyEndDate || v.warrantyEndDate >= v.commissioningDate, {
    path: ['warrantyEndDate'],
    message: 'validation.warrantyBeforeCommissioning',
  })

export type EquipmentFormValues = z.infer<typeof equipmentSchema>

export function defaults(equipment: Equipment | undefined): EquipmentFormValues {
  return {
    code: equipment?.code ?? '',
    name: equipment?.name ?? '',
    family: equipment?.family ?? 'PRESS',
    siteId: equipment?.site.id ?? '',
    areaId: equipment?.area.id ?? '',
    parentId: equipment?.parent?.id ?? '',
    brand: equipment?.brand ?? '',
    model: equipment?.model ?? '',
    serialNumber: equipment?.serialNumber ?? '',
    commissioningDate: equipment?.commissioningDate ?? '',
    criticality: equipment?.criticality ?? 'B',
    status: equipment?.status ?? 'RUNNING',
    productionValuePerHour: equipment?.productionValuePerHour?.toString() ?? '',
    supplierId: equipment?.supplier?.id ?? '',
    warrantyEndDate: equipment?.warrantyEndDate ?? '',
  }
}

export function toPayload(values: EquipmentFormValues, version?: number): EquipmentPayload {
  const orNull = (v: string) => (v.trim() === '' ? null : v.trim())
  return {
    areaId: values.areaId,
    parentId: orNull(values.parentId),
    code: values.code.trim(),
    name: values.name.trim(),
    family: values.family,
    brand: orNull(values.brand),
    model: orNull(values.model),
    serialNumber: orNull(values.serialNumber),
    commissioningDate: orNull(values.commissioningDate),
    criticality: values.criticality,
    status: values.status,
    productionValuePerHour: values.productionValuePerHour === ''
      ? null : Number(values.productionValuePerHour.replace(',', '.')),
    supplierId: orNull(values.supplierId),
    warrantyEndDate: orNull(values.warrantyEndDate),
    version,
  }
}
