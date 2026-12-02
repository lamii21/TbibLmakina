import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useForm, useWatch } from 'react-hook-form'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { FormField } from '@/components/FormField'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { areasApi, equipmentApi, sitesApi, suppliersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { ApiError } from '@/lib/http'
import { CRITICALITIES, EQUIPMENT_FAMILIES, EQUIPMENT_STATUSES, type Equipment } from '@/lib/types'
import { defaults, equipmentSchema, toPayload, type EquipmentFormValues } from './equipmentForm'

/** Création (/equipment/new) ou modification (/equipment/:id/edit) d'un équipement. */
export function EquipmentFormPage() {
  const { id } = useParams()
  const isEdit = id !== undefined
  const { t } = useTranslation()
  const equipmentQuery = useQuery({ queryKey: ['equipment', id], queryFn: () => equipmentApi.get(id!), enabled: isEdit })

  if (isEdit && equipmentQuery.isPending) {
    return <p className="text-muted-foreground">{t('common.loading')}</p>
  }
  if (isEdit && equipmentQuery.isError) {
    return (
      <p role="alert" className="text-destructive">
        {errorMessage(equipmentQuery.error, t)}
      </p>
    )
  }
  return <EquipmentForm key={equipmentQuery.data?.version ?? 'new'} equipment={equipmentQuery.data} />
}

function EquipmentForm({ equipment }: { equipment: Equipment | undefined }) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const isEdit = equipment !== undefined
  const [formError, setFormError] = useState<string | null>(null)

  const {
    register,
    control,
    handleSubmit,
    setValue,
    setError,
    formState: { errors },
  } = useForm<EquipmentFormValues>({ resolver: zodResolver(equipmentSchema), defaultValues: defaults(equipment) })

  const siteId = useWatch({ control, name: 'siteId' })
  const areaId = useWatch({ control, name: 'areaId' })

  const sitesQuery = useQuery({ queryKey: ['sites', 'all'], queryFn: sitesApi.list, staleTime: 60_000 })
  const suppliersQuery = useQuery({ queryKey: ['suppliers'], queryFn: suppliersApi.list, staleTime: 60_000 })
  const areasQuery = useQuery({
    queryKey: ['areas', siteId],
    queryFn: () => areasApi.list(siteId),
    enabled: siteId !== '',
    staleTime: 60_000,
  })
  // Parents possibles : équipements de la même zone (règle de l'arborescence), sauf lui-même.
  const parentsQuery = useQuery({
    queryKey: ['equipment', 'parents', areaId],
    queryFn: () => equipmentApi.search({ areaId, page: 0, size: 100, sort: 'code,asc' }),
    enabled: areaId !== '',
  })
  const parentOptions = (parentsQuery.data?.content ?? []).filter((e) => e.id !== equipment?.id)

  // Valeurs actuelles affichées tant que les listes ne sont pas chargées (sinon le select
  // natif afficherait « Choisir » alors que la valeur du formulaire est renseignée).
  const fallback = (loaded: boolean, ref: { id: string; label: string } | null | undefined) =>
    !loaded && ref ? <option value={ref.id}>{ref.label}</option> : null

  const mutation = useMutation({
    mutationFn: (values: EquipmentFormValues) =>
      isEdit
        ? equipmentApi.update(equipment.id, toPayload(values, equipment.version))
        : equipmentApi.create(toPayload(values)),
    onSuccess: (saved) => {
      toast.success(isEdit ? t('equipment.saved') : t('equipment.created', { code: saved.code }))
      void queryClient.invalidateQueries({ queryKey: ['equipment'] })
      void queryClient.invalidateQueries({ queryKey: ['equipment-tree'] })
      navigate(`/equipment/${saved.id}`)
    },
    onError: (error) => {
      if (error instanceof ApiError && error.code === 'CODE_ALREADY_USED') {
        setError('code', { message: 'errors.CODE_ALREADY_USED' })
        return
      }
      if (error instanceof ApiError && error.code === 'INVALID_HIERARCHY') {
        setError('parentId', { message: 'errors.INVALID_HIERARCHY' })
        return
      }
      if (error instanceof ApiError && error.code === 'VALIDATION_FAILED' && error.errors.length > 0) {
        for (const fieldError of error.errors) {
          setError(fieldError.field as keyof EquipmentFormValues, { message: 'validation.invalid' })
        }
        return
      }
      setFormError(errorMessage(error, t))
    },
  })

  const title = isEdit ? t('equipment.editTitle', { code: equipment.code }) : t('equipment.createTitle')

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={title}
        breadcrumbs={[
          { label: t('equipment.title'), to: '/equipment' },
          ...(isEdit ? [{ label: equipment.code, to: `/equipment/${equipment.id}` }] : []),
          { label: isEdit ? t('common.edit') : t('equipment.create') },
        ]}
      />

      <form noValidate onSubmit={handleSubmit((values) => mutation.mutate(values))} className="flex flex-col gap-4">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('equipment.form.identification')}</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <FormField id="code" label={t('equipment.fields.code')} error={errors.code?.message} required
              hint={t('equipment.form.codeHint')}>
              <Input dir="ltr" className="font-mono uppercase" {...register('code')} />
            </FormField>
            <FormField id="name" label={t('equipment.fields.name')} error={errors.name?.message} required
              className="lg:col-span-2">
              <Input {...register('name')} />
            </FormField>
            <FormField id="family" label={t('equipment.fields.family')} error={errors.family?.message} required>
              <NativeSelect {...register('family')}>
                {EQUIPMENT_FAMILIES.map((f) => (
                  <option key={f} value={f}>
                    {t(`equipment.family.${f}`)}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
            <FormField id="criticality" label={t('equipment.fields.criticality')} required
              hint={t('equipment.form.criticalityHint')}>
              <NativeSelect {...register('criticality')}>
                {CRITICALITIES.map((c) => (
                  <option key={c} value={c}>
                    {c} — {t(`equipment.criticality.${c}`)}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
            <FormField id="status" label={t('equipment.fields.status')} required>
              <NativeSelect {...register('status')}>
                {EQUIPMENT_STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {t(`equipment.status.${s}`)}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('equipment.form.location')}</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <FormField id="siteId" label={t('equipment.fields.site')} error={errors.siteId?.message} required>
              <NativeSelect
                key={sitesQuery.data ? 'loaded' : 'loading'}
                {...register('siteId', {
                  onChange: () => {
                    setValue('areaId', '')
                    setValue('parentId', '')
                  },
                })}
              >
                <option value="">{t('equipment.form.choose')}</option>
                {fallback(!!sitesQuery.data, equipment && { id: equipment.site.id, label: equipment.site.name })}
                {(sitesQuery.data?.content ?? []).map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
            <FormField id="areaId" label={t('equipment.fields.area')} error={errors.areaId?.message} required>
              <NativeSelect key={areasQuery.data ? 'loaded' : 'loading'} disabled={siteId === ''} {...register('areaId', { onChange: () => setValue('parentId', '') })}>
                <option value="">{t('equipment.form.choose')}</option>
                {fallback(!!areasQuery.data, equipment && { id: equipment.area.id, label: equipment.area.name })}
                {(areasQuery.data?.content ?? []).map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.parent ? `${a.parent.name} › ${a.name}` : a.name}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
            <FormField id="parentId" label={t('equipment.fields.parent')} error={errors.parentId?.message}
              hint={t('equipment.form.parentHint')}>
              <NativeSelect key={parentsQuery.data ? 'loaded' : 'loading'} disabled={areaId === ''} {...register('parentId')}>
                <option value="">{t('equipment.form.noParent')}</option>
                {fallback(!!parentsQuery.data, equipment?.parent &&
                  { id: equipment.parent.id, label: equipment.parent.code + ' — ' + equipment.parent.name })}
                {parentOptions.map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.code} — {e.name}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('equipment.form.technical')}</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <FormField id="brand" label={t('equipment.fields.brand')} error={errors.brand?.message}>
              <Input {...register('brand')} />
            </FormField>
            <FormField id="model" label={t('equipment.fields.model')} error={errors.model?.message}>
              <Input {...register('model')} />
            </FormField>
            <FormField id="serialNumber" label={t('equipment.fields.serialNumber')} error={errors.serialNumber?.message}>
              <Input dir="ltr" {...register('serialNumber')} />
            </FormField>
            <FormField id="commissioningDate" label={t('equipment.fields.commissioningDate')}>
              <Input type="date" {...register('commissioningDate')} />
            </FormField>
            <FormField id="supplierId" label={t('equipment.fields.supplier')}>
              <NativeSelect key={suppliersQuery.data ? 'loaded' : 'loading'} {...register('supplierId')}>
                <option value="">{t('equipment.form.noSupplier')}</option>
                {fallback(!!suppliersQuery.data, equipment?.supplier &&
                  { id: equipment.supplier.id, label: equipment.supplier.name })}
                {(suppliersQuery.data?.content ?? []).map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
            <FormField id="warrantyEndDate" label={t('equipment.fields.warrantyEndDate')}
              error={errors.warrantyEndDate?.message}>
              <Input type="date" {...register('warrantyEndDate')} />
            </FormField>
            <FormField id="productionValuePerHour" label={t('equipment.fields.productionValuePerHour')}
              error={errors.productionValuePerHour?.message} hint={t('equipment.form.productionValueHint')}>
              <Input inputMode="decimal" dir="ltr" {...register('productionValuePerHour')} />
            </FormField>
          </CardContent>
        </Card>

        {formError && (
          <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">
            {formError}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button variant="outline" asChild>
            <Link to={isEdit ? `/equipment/${equipment.id}` : '/equipment'}>{t('common.cancel')}</Link>
          </Button>
          <Button type="submit" disabled={mutation.isPending}>
            {mutation.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('common.save')}
          </Button>
        </div>
      </form>
    </div>
  )
}
