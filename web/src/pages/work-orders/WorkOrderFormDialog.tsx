import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { equipmentApi, techniciansApi, workOrdersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { fromDateTimeLocalValue, toDateTimeLocalValue } from '@/lib/format'
import { MANUAL_WORK_ORDER_TYPES, PRIORITIES, type Equipment, type Priority, type WorkOrderDetail, type WorkOrderType } from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { uuidV7 } from '@/lib/uuid'
import { TechnicianPicker } from '../work-requests/TechnicianPicker'

interface WorkOrderFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  onCreated: (detail: WorkOrderDetail) => void
}

/** Création directe d'un OT, sans DI (EF-12). Avec techniciens et date prévue, il est créé « Planifié ». */
export function WorkOrderFormDialog({ open, onOpenChange, onCreated }: WorkOrderFormDialogProps) {
  const { t } = useTranslation()
  const [id] = useState(() => uuidV7())
  const [equipmentSearch, setEquipmentSearch] = useState('')
  const q = useDebouncedValue(equipmentSearch.trim(), 300)
  const [equipment, setEquipment] = useState<Equipment | null>(null)
  const [type, setType] = useState<WorkOrderType>('CORRECTIVE')
  const [priority, setPriority] = useState<Priority>('MEDIUM')
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [plannedStart, setPlannedStart] = useState('')
  const [estimatedMinutes, setEstimatedMinutes] = useState('')
  const [technicianIds, setTechnicianIds] = useState<string[]>([])
  const [stopped, setStopped] = useState(false)
  const [downtimeStart, setDowntimeStart] = useState(() => toDateTimeLocalValue(new Date()))
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const equipmentQuery = useQuery({
    queryKey: ['equipment', 'pick', q],
    queryFn: () => equipmentApi.search({ q, page: 0, size: 8, sort: 'code,asc' }),
    enabled: open && !equipment && q.length > 0,
  })
  const technicians = useQuery({ queryKey: ['technicians'], queryFn: techniciansApi.list, enabled: open })

  const mutation = useMutation({
    mutationFn: () =>
      workOrdersApi.create({
        id,
        equipmentId: equipment!.id,
        type,
        priority,
        title: title.trim(),
        description: description.trim() || null,
        plannedStart: plannedStart ? fromDateTimeLocalValue(plannedStart) : null,
        estimatedMinutes: estimatedMinutes ? Number(estimatedMinutes) : null,
        technicianIds,
        downtimeStart: stopped ? fromDateTimeLocalValue(downtimeStart) : null,
      }),
    onSuccess: onCreated,
    onError: (error) => setFormError(errorMessage(error, t)),
  })

  const minutesInvalid = estimatedMinutes !== '' && !(Number(estimatedMinutes) > 0 && Number.isInteger(Number(estimatedMinutes)))
  const submit = (event: React.FormEvent) => {
    event.preventDefault()
    setSubmitted(true)
    if (!equipment || !title.trim() || minutesInvalid) return
    setFormError(null)
    mutation.mutate()
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto" closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('workOrders.createTitle')}</DialogTitle>
          <DialogDescription>{t('workOrders.createHint')}</DialogDescription>
        </DialogHeader>
        <form id="wo-form" noValidate onSubmit={submit} className="grid gap-4 sm:grid-cols-2">
          <div className="flex flex-col gap-2 sm:col-span-2">
            <FormField
              id="woEquipment"
              label={t('workOrders.fields.equipment')}
              error={submitted && !equipment ? 'validation.required' : undefined}
              required
            >
              <Input
                type="search"
                placeholder={t('equipment.searchPlaceholder')}
                value={equipment ? `${equipment.code} — ${equipment.name}` : equipmentSearch}
                onChange={(event) => {
                  setEquipment(null)
                  setEquipmentSearch(event.target.value)
                }}
              />
            </FormField>
            {!equipment && (equipmentQuery.data?.content.length ?? 0) > 0 && (
              <ul className="rounded-md border" aria-label={t('workOrders.equipmentResults')}>
                {equipmentQuery.data!.content.map((item) => (
                  <li key={item.id}>
                    <button
                      type="button"
                      className="w-full px-3 py-2 text-start text-sm hover:bg-muted"
                      onClick={() => setEquipment(item)}
                    >
                      <span dir="ltr" className="font-medium">{item.code}</span> — {item.name}
                      <span className="text-xs text-muted-foreground"> · {item.area.name}</span>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
          <FormField
            id="woTitle"
            label={t('workOrders.fields.title')}
            className="sm:col-span-2"
            error={submitted && !title.trim() ? 'validation.required' : undefined}
            required
          >
            <Input value={title} maxLength={200} onChange={(e) => setTitle(e.target.value)} />
          </FormField>
          <FormField id="woFormType" label={t('workOrders.fields.type')} required>
            <NativeSelect value={type} onChange={(e) => setType(e.target.value as WorkOrderType)}>
              {MANUAL_WORK_ORDER_TYPES.map((value) => (
                <option key={value} value={value}>{t(`workOrders.type.${value}`)}</option>
              ))}
            </NativeSelect>
          </FormField>
          <FormField id="woFormPriority" label={t('workOrders.fields.priority')} required>
            <NativeSelect value={priority} onChange={(e) => setPriority(e.target.value as Priority)}>
              {PRIORITIES.map((value) => (
                <option key={value} value={value}>{t(`priority.${value}`)}</option>
              ))}
            </NativeSelect>
          </FormField>
          <FormField id="woDescription" label={t('workOrders.fields.description')} className="sm:col-span-2">
            <Textarea value={description} maxLength={5000} onChange={(e) => setDescription(e.target.value)} />
          </FormField>
          <FormField id="woFormPlannedStart" label={t('workOrders.fields.plannedStart')}>
            <Input type="datetime-local" value={plannedStart} onChange={(e) => setPlannedStart(e.target.value)} />
          </FormField>
          <FormField id="woFormEstimated" label={t('workOrders.fields.estimatedMinutes')}
            error={minutesInvalid ? 'validation.number' : undefined}>
            <Input type="number" min={1} value={estimatedMinutes} onChange={(e) => setEstimatedMinutes(e.target.value)} />
          </FormField>
          <fieldset className="flex flex-col gap-2 sm:col-span-2">
            <legend className="mb-2 text-sm font-medium">{t('workOrders.fields.technicians')}</legend>
            <TechnicianPicker technicians={technicians.data ?? []} selected={technicianIds} onChange={setTechnicianIds} />
          </fieldset>
          <div className="flex flex-col gap-2 sm:col-span-2">
            <label className="flex items-center gap-2 text-sm">
              <Checkbox checked={stopped} onCheckedChange={(value) => setStopped(value === true)} />
              {t('workOrders.machineStoppedSince')}
            </label>
            {stopped && (
              <Input type="datetime-local" aria-label={t('workOrders.fields.downtimeStart')} value={downtimeStart}
                onChange={(e) => setDowntimeStart(e.target.value)} />
            )}
          </div>
          {formError && (
            <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive sm:col-span-2">{formError}</p>
          )}
        </form>
        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>{t('common.cancel')}</Button>
          <Button type="submit" form="wo-form" variant="accent" disabled={mutation.isPending}>
            {mutation.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('workOrders.create')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
