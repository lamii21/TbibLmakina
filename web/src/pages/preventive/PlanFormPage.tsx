import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { FormField } from '@/components/FormField'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { equipmentApi, metersApi, preventiveApi, techniciansApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { ApiError } from '@/lib/http'
import { dayKey } from '@/lib/planning'
import {
  emptyPlanForm,
  formToPayload,
  planToForm,
  usesCalendar,
  usesMeter,
  validatePlanForm,
  type PlanFormErrors,
  type PlanFormValues,
} from '@/lib/preventive'
import {
  INTERVAL_UNITS,
  PRIORITIES,
  TRIGGER_TYPES,
  type IntervalUnit,
  type PlanDetail,
  type Priority,
  type TriggerType,
} from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { uuidV7 } from '@/lib/uuid'
import { RoutineEditor } from './RoutineEditor'

/** Création et modification d'un plan préventif (EF-20, EF-21, EF-23). */
export function PlanFormPage() {
  const { id } = useParams()
  const { t } = useTranslation()
  const existing = useQuery({ queryKey: ['preventive', 'detail', id], queryFn: () => preventiveApi.get(id!), enabled: !!id })

  if (id && existing.isPending) {
    return (
      <div className="flex items-center gap-2 p-8 text-muted-foreground" role="status">
        <Loader2 className="size-5 animate-spin" aria-hidden />
        {t('common.loading')}
      </div>
    )
  }
  if (existing.isError) return <p role="alert" className="p-8 text-destructive">{errorMessage(existing.error, t)}</p>
  // Le formulaire est monté une fois le plan chargé : ses valeurs initiales en viennent directement.
  return <PlanForm key={id ?? 'new'} existing={existing.data} />
}

function PlanForm({ existing }: { existing: PlanDetail | undefined }) {
  const editing = !!existing
  const id = existing?.summary.id
  const [params] = useSearchParams()
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [values, setValues] = useState<PlanFormValues>(() =>
    existing ? planToForm(existing) : emptyPlanForm(params.get('equipmentId') ?? '', dayKey(new Date())))
  const [equipmentLabel, setEquipmentLabel] = useState(() =>
    existing ? `${existing.summary.equipment.code} — ${existing.summary.equipment.name}` : '')
  const [submitted, setSubmitted] = useState(false)
  const [serverErrors, setServerErrors] = useState<PlanFormErrors>({})
  // L'id est fixé à l'ouverture du formulaire : un double envoi ne crée pas deux plans.
  const [newId] = useState(() => uuidV7())

  const [equipmentSearch, setEquipmentSearch] = useState('')
  const q = useDebouncedValue(equipmentSearch.trim(), 300)
  const equipmentQuery = useQuery({
    queryKey: ['equipment', 'pick', q],
    queryFn: () => equipmentApi.search({ q, page: 0, size: 8, sort: 'code,asc' }),
    enabled: !values.equipmentId && q.length > 0,
  })
  const preselected = useQuery({
    queryKey: ['equipment', values.equipmentId],
    queryFn: () => equipmentApi.get(values.equipmentId),
    enabled: !!values.equipmentId && !equipmentLabel,
  })
  // Équipement présélectionné (?equipmentId=, depuis la fiche équipement) : libellé chargé à part.
  const shownLabel = equipmentLabel
    || (preselected.data?.id === values.equipmentId ? `${preselected.data.code} — ${preselected.data.name}` : '')

  const meters = useQuery({
    queryKey: ['equipment', values.equipmentId, 'meters'],
    queryFn: () => metersApi.list(values.equipmentId),
    enabled: !!values.equipmentId,
  })
  const counters = (meters.data ?? []).filter((m) => m.kind === 'COUNTER')
  const technicians = useQuery({ queryKey: ['technicians'], queryFn: techniciansApi.list })

  const set = <K extends keyof PlanFormValues>(key: K, value: PlanFormValues[K]) => {
    setValues((current) => ({ ...current, [key]: value }))
    setServerErrors((current) => ({ ...current, [key]: undefined }))
  }

  const save = useMutation({
    mutationFn: () => {
      const version = existing?.summary.version
      return editing
        ? preventiveApi.update(id!, formToPayload(values, version))
        : preventiveApi.create({ ...formToPayload(values), id: newId })
    },
    onSuccess: (detail) => {
      toast.success(t(editing ? 'preventive.saved' : 'preventive.created'))
      void queryClient.invalidateQueries({ queryKey: ['preventive'] })
      navigate(`/preventive/${detail.summary.id}`)
    },
    onError: (error) => {
      if (error instanceof ApiError && error.errors.length > 0) {
        // errors[].field de l'API : « tasks[2].minValue » devient « tasks.2.minValue ».
        setServerErrors(Object.fromEntries(error.errors.map((e) =>
          [e.field.replace(/\[(\d+)\]/g, '.$1'), serverErrorKey(e.constraint)])))
      }
      if (error instanceof ApiError && error.code === 'PLAN_METER_INVALID') {
        setServerErrors({ meterId: 'errors.PLAN_METER_INVALID' })
      }
      toast.error(errorMessage(error, t))
    },
  })

  const errors = { ...(submitted ? validatePlanForm(values) : {}), ...stripEmpty(serverErrors) }
  const error = (key: string) => errors[key]

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        breadcrumbs={[
          { label: t('preventive.title'), to: '/preventive' },
          ...(existing ? [{ label: existing.summary.name, to: `/preventive/${id}` }] : []),
          { label: editing ? t('common.edit') : t('preventive.create') },
        ]}
        title={editing ? t('preventive.editTitle') : t('preventive.createTitle')}
      />
      <form
        noValidate
        className="flex flex-col gap-4"
        onSubmit={(event) => {
          event.preventDefault()
          setSubmitted(true)
          if (Object.keys(validatePlanForm(values)).length === 0) save.mutate()
        }}
      >
        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('preventive.sections.general')}</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 md:grid-cols-2">
            <div className="flex flex-col gap-2 md:col-span-2">
              <FormField id="planEquipment" label={t('preventive.fields.equipment')} required error={error('equipmentId')}>
                <Input
                  type="search"
                  disabled={editing}
                  placeholder={t('equipment.searchPlaceholder')}
                  value={values.equipmentId ? shownLabel : equipmentSearch}
                  onChange={(event) => {
                    set('equipmentId', '')
                    set('meterId', '')
                    setEquipmentLabel('')
                    setEquipmentSearch(event.target.value)
                  }}
                />
              </FormField>
              {!values.equipmentId && (equipmentQuery.data?.content.length ?? 0) > 0 && (
                <ul className="rounded-md border" aria-label={t('workOrders.equipmentResults')}>
                  {equipmentQuery.data!.content.map((item) => (
                    <li key={item.id}>
                      <button
                        type="button"
                        className="w-full px-3 py-2 text-start text-sm hover:bg-muted"
                        onClick={() => {
                          set('equipmentId', item.id)
                          setEquipmentLabel(`${item.code} — ${item.name}`)
                        }}
                      >
                        <bdi dir="ltr" className="font-medium">{item.code}</bdi> — {item.name}
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </div>
            <FormField id="planName" label={t('preventive.fields.name')} required error={error('name')} className="md:col-span-2">
              <Input maxLength={200} value={values.name} onChange={(event) => set('name', event.target.value)} />
            </FormField>
            <FormField id="planDescription" label={t('preventive.fields.description')} className="md:col-span-2">
              <Textarea rows={3} maxLength={5000} value={values.description}
                onChange={(event) => set('description', event.target.value)} />
            </FormField>
            <FormField id="planPriority" label={t('preventive.fields.priority')}>
              <NativeSelect value={values.priority} onChange={(event) => set('priority', event.target.value as Priority)}>
                {PRIORITIES.map((p) => <option key={p} value={p}>{t(`priority.${p}`)}</option>)}
              </NativeSelect>
            </FormField>
            <FormField id="planEstimated" label={t('preventive.fields.estimatedMinutes')} error={error('estimatedMinutes')}>
              <Input inputMode="numeric" dir="ltr" value={values.estimatedMinutes}
                onChange={(event) => set('estimatedMinutes', event.target.value)} />
            </FormField>
            <FormField id="planTechnician" label={t('preventive.fields.defaultTechnician')} error={error('defaultTechnicianId')}>
              <NativeSelect value={values.defaultTechnicianId} onChange={(event) => set('defaultTechnicianId', event.target.value)}>
                <option value="">{t('preventive.noTechnician')}</option>
                {technicians.data?.map((tech) => <option key={tech.id} value={tech.id}>{tech.name}</option>)}
              </NativeSelect>
            </FormField>
            <FormField id="planSkills" label={t('preventive.fields.skills')} hint={t('preventive.skillsHint')}>
              <Input value={values.requiredSkills} onChange={(event) => set('requiredSkills', event.target.value)} />
            </FormField>
            <label className="flex items-center gap-2 text-sm md:col-span-2">
              <input type="checkbox" className="size-4 accent-[var(--color-accent)]" checked={values.active}
                onChange={(event) => set('active', event.target.checked)} />
              {t('preventive.activeLabel')}
            </label>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('preventive.sections.rule')}</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 md:grid-cols-2">
            <fieldset className="flex flex-col gap-2 md:col-span-2">
              <legend className="mb-2 text-sm font-medium">{t('preventive.fields.trigger')}</legend>
              <div className="flex flex-wrap gap-4">
                {TRIGGER_TYPES.map((type) => (
                  <label key={type} className="flex items-start gap-2 text-sm">
                    <input type="radio" name="triggerType" className="mt-0.5 size-4 accent-[var(--color-accent)]"
                      checked={values.triggerType === type} onChange={() => set('triggerType', type as TriggerType)} />
                    <span className="flex flex-col">
                      <span className="font-medium">{t(`preventive.trigger.${type}`)}</span>
                      <span className="text-xs text-muted-foreground">{t(`preventive.triggerHint.${type}`)}</span>
                    </span>
                  </label>
                ))}
              </div>
            </fieldset>
            {usesCalendar(values.triggerType) && (
              <div className="grid grid-cols-2 gap-2">
                <FormField id="planInterval" label={t('preventive.fields.intervalValue')} required error={error('intervalValue')}>
                  <Input inputMode="numeric" dir="ltr" value={values.intervalValue}
                    onChange={(event) => set('intervalValue', event.target.value)} />
                </FormField>
                <FormField id="planUnit" label={t('preventive.fields.intervalUnit')} required>
                  <NativeSelect value={values.intervalUnit}
                    onChange={(event) => set('intervalUnit', event.target.value as IntervalUnit)}>
                    {INTERVAL_UNITS.map((u) => <option key={u} value={u}>{t(`preventive.unit.${u}`)}</option>)}
                  </NativeSelect>
                </FormField>
              </div>
            )}
            {usesMeter(values.triggerType) && (
              <>
                <FormField id="planMeter" label={t('preventive.fields.meter')} required error={error('meterId')}
                  hint={values.equipmentId && meters.isSuccess && counters.length === 0 ? t('preventive.noCounter') : undefined}>
                  <NativeSelect value={values.meterId} disabled={!values.equipmentId}
                    onChange={(event) => set('meterId', event.target.value)}>
                    <option value="">{t('preventive.chooseMeter')}</option>
                    {counters.map((m) => <option key={m.id} value={m.id}>{m.name} ({m.unit})</option>)}
                  </NativeSelect>
                </FormField>
                <FormField id="planMeterInterval" required error={error('meterInterval')}
                  label={`${t('preventive.fields.meterInterval')}${unitSuffix(counters, values.meterId)}`}>
                  <Input inputMode="decimal" dir="ltr" value={values.meterInterval}
                    onChange={(event) => set('meterInterval', event.target.value)} />
                </FormField>
                <FormField id="planMeterStart" error={error('meterStartValue')} hint={t('preventive.meterStartHint')}
                  label={`${t('preventive.fields.meterStartValue')}${unitSuffix(counters, values.meterId)}`}>
                  <Input inputMode="decimal" dir="ltr" value={values.meterStartValue}
                    onChange={(event) => set('meterStartValue', event.target.value)} />
                </FormField>
              </>
            )}
            <FormField id="planStart" label={t('preventive.fields.startDate')} hint={t('preventive.startDateHint')}>
              <Input type="date" value={values.startDate} onChange={(event) => set('startDate', event.target.value)} />
            </FormField>
            <FormField id="planLead" label={t('preventive.fields.leadTime')} error={error('leadTimeDays')}
              hint={t('preventive.leadTimeHint')}>
              <Input inputMode="numeric" dir="ltr" value={values.leadTimeDays}
                onChange={(event) => set('leadTimeDays', event.target.value)} />
            </FormField>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('preventive.sections.routine')}</CardTitle>
            <p className="text-sm text-muted-foreground">{t('preventive.routine.hint')}</p>
          </CardHeader>
          <CardContent>
            <RoutineEditor steps={values.tasks} onChange={(tasks) => set('tasks', tasks)} errors={errors} />
          </CardContent>
        </Card>

        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => navigate(editing ? `/preventive/${id}` : '/preventive')}>
            {t('common.cancel')}
          </Button>
          <Button type="submit" variant="accent" disabled={save.isPending}>
            {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('common.save')}
          </Button>
        </div>
      </form>
    </div>
  )
}

function unitSuffix(counters: { id: string; unit: string }[], meterId: string) {
  const unit = counters.find((m) => m.id === meterId)?.unit
  return unit ? ` (${unit})` : ''
}

function serverErrorKey(constraint: string) {
  if (constraint === 'NotNull' || constraint === 'NotBlank') return 'validation.required'
  if (constraint === 'Range') return 'preventive.errors.range'
  return 'validation.invalid'
}

function stripEmpty(errors: PlanFormErrors): PlanFormErrors {
  return Object.fromEntries(Object.entries(errors).filter(([, v]) => !!v))
}
