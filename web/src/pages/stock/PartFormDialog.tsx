import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { partsApi, suppliersApi, type PartPayload } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { parseDecimal } from '@/lib/stock'
import { CRITICALITIES, PART_CATEGORIES, type Criticality, type Part, type PartCategory } from '@/lib/types'
import { uuidV7 } from '@/lib/uuid'

interface Form {
  reference: string
  name: string
  description: string
  category: PartCategory
  unit: string
  warehouse: string
  aisle: string
  bin: string
  minStock: string
  safetyStock: string
  reorderQuantity: string
  criticality: Criticality
  preferredSupplierId: string
}

function initial(part: Part | null): Form {
  return {
    reference: part?.reference ?? '',
    name: part?.name ?? '',
    description: part?.description ?? '',
    category: part?.category ?? 'OTHER',
    unit: part?.unit ?? 'u',
    warehouse: part?.warehouse ?? '',
    aisle: part?.aisle ?? '',
    bin: part?.bin ?? '',
    minStock: String(part?.minStock ?? 0),
    safetyStock: String(part?.safetyStock ?? 0),
    reorderQuantity: part?.reorderQuantity == null ? '' : String(part.reorderQuantity),
    criticality: part?.criticality ?? 'C',
    preferredSupplierId: part?.preferredSupplier?.id ?? '',
  }
}

const blank = (value: string) => (value.trim() === '' ? null : value.trim())

/**
 * Création et modification d'une pièce (magasinier, STOCK_WRITE). Les quantités et le PMP ne se
 * saisissent pas ici : ils viennent des mouvements (ADR 0013).
 */
export function PartFormDialog({ part, onClose }: { part: Part | null; onClose: () => void }) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [form, setForm] = useState<Form>(() => initial(part))
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [id] = useState(() => uuidV7())
  const suppliers = useQuery({ queryKey: ['suppliers'], queryFn: suppliersApi.list })

  const set = <K extends keyof Form>(key: K, value: Form[K]) => setForm((current) => ({ ...current, [key]: value }))
  const minStock = parseDecimal(form.minStock)
  const safetyStock = parseDecimal(form.safetyStock)
  const reorderQuantity = parseDecimal(form.reorderQuantity)
  const errors = {
    reference: !/^[A-Za-z0-9_./ -]{1,64}$/.test(form.reference.trim()) ? 'stock.form.referenceFormat' : undefined,
    name: form.name.trim() === '' ? 'validation.required' : undefined,
    unit: form.unit.trim() === '' ? 'validation.required' : undefined,
    minStock: minStock === null || minStock < 0 ? 'stock.form.positiveOrZero' : undefined,
    safetyStock: safetyStock === null || safetyStock < 0 ? 'stock.form.positiveOrZero' : undefined,
    reorderQuantity: form.reorderQuantity.trim() !== '' && (reorderQuantity === null || reorderQuantity <= 0)
      ? 'stock.form.positive' : undefined,
  }
  const invalid = Object.values(errors).some(Boolean)

  const save = useMutation({
    mutationFn: () => {
      const payload: PartPayload = {
        reference: form.reference.trim(),
        name: form.name.trim(),
        description: blank(form.description),
        category: form.category,
        unit: form.unit.trim(),
        warehouse: blank(form.warehouse),
        aisle: blank(form.aisle),
        bin: blank(form.bin),
        minStock: minStock ?? 0,
        safetyStock: safetyStock ?? 0,
        reorderQuantity: form.reorderQuantity.trim() === '' ? null : reorderQuantity,
        criticality: form.criticality,
        preferredSupplierId: form.preferredSupplierId || null,
      }
      return part ? partsApi.update(part.id, { ...payload, version: part.version }) : partsApi.create({ ...payload, id })
    },
    onSuccess: (saved) => {
      void queryClient.invalidateQueries({ queryKey: ['parts'] })
      toast.success(t(part ? 'stock.form.updated' : 'stock.form.created'))
      onClose()
      if (!part) navigate(`/stock/parts/${saved.id}`)
    },
    onError: (error) => setFormError(errorMessage(error, t)),
  })

  const err = (key: keyof typeof errors) => (submitted ? errors[key] : undefined)
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')} className="max-w-2xl">
        <DialogHeader>
          <DialogTitle>{t(part ? 'stock.form.editTitle' : 'stock.form.createTitle')}</DialogTitle>
          <DialogDescription>{t('stock.form.hint')}</DialogDescription>
        </DialogHeader>
        <form
          id="part-form"
          noValidate
          className="grid gap-3 sm:grid-cols-2"
          onSubmit={(event) => {
            event.preventDefault()
            setSubmitted(true)
            if (!invalid) {
              setFormError(null)
              save.mutate()
            }
          }}
        >
          <FormField id="part-reference" label={t('stock.fields.reference')} error={err('reference')} required>
            <Input dir="ltr" value={form.reference} onChange={(e) => set('reference', e.target.value)} />
          </FormField>
          <FormField id="part-name" label={t('stock.fields.name')} error={err('name')} required>
            <Input value={form.name} onChange={(e) => set('name', e.target.value)} />
          </FormField>
          <FormField id="part-category" label={t('stock.fields.category')} required>
            <NativeSelect value={form.category} onChange={(e) => set('category', e.target.value as PartCategory)}>
              {PART_CATEGORIES.map((value) => (
                <option key={value} value={value}>{t(`stock.category.${value}`)}</option>
              ))}
            </NativeSelect>
          </FormField>
          <FormField id="part-unit" label={t('stock.fields.unit')} error={err('unit')} hint={t('stock.form.unitHint')} required>
            <Input value={form.unit} onChange={(e) => set('unit', e.target.value)} maxLength={16} />
          </FormField>
          <div className="grid grid-cols-3 gap-2 sm:col-span-2">
            <FormField id="part-warehouse" label={t('stock.fields.warehouse')}>
              <Input dir="ltr" value={form.warehouse} onChange={(e) => set('warehouse', e.target.value)} maxLength={64} />
            </FormField>
            <FormField id="part-aisle" label={t('stock.fields.aisle')}>
              <Input dir="ltr" value={form.aisle} onChange={(e) => set('aisle', e.target.value)} maxLength={16} />
            </FormField>
            <FormField id="part-bin" label={t('stock.fields.bin')}>
              <Input dir="ltr" value={form.bin} onChange={(e) => set('bin', e.target.value)} maxLength={16} />
            </FormField>
          </div>
          <FormField id="part-min" label={t('stock.fields.minStock')} error={err('minStock')} required>
            <Input inputMode="decimal" dir="ltr" value={form.minStock} onChange={(e) => set('minStock', e.target.value)} />
          </FormField>
          <FormField id="part-safety" label={t('stock.fields.safetyStock')} error={err('safetyStock')} required>
            <Input inputMode="decimal" dir="ltr" value={form.safetyStock} onChange={(e) => set('safetyStock', e.target.value)} />
          </FormField>
          <FormField id="part-reorder" label={t('stock.fields.reorderQuantity')} error={err('reorderQuantity')}
            hint={t('stock.form.reorderHint')}>
            <Input inputMode="decimal" dir="ltr" value={form.reorderQuantity}
              onChange={(e) => set('reorderQuantity', e.target.value)} />
          </FormField>
          <FormField id="part-criticality" label={t('stock.fields.criticality')} required>
            <NativeSelect value={form.criticality} onChange={(e) => set('criticality', e.target.value as Criticality)}>
              {CRITICALITIES.map((value) => (
                <option key={value} value={value}>{t(`equipment.criticality.${value}`)}</option>
              ))}
            </NativeSelect>
          </FormField>
          <FormField id="part-supplier" label={t('stock.fields.preferredSupplier')} className="sm:col-span-2">
            <NativeSelect value={form.preferredSupplierId} onChange={(e) => set('preferredSupplierId', e.target.value)}>
              <option value="">{t('stock.form.noSupplier')}</option>
              {(suppliers.data?.content ?? []).map((s) => (
                <option key={s.id} value={s.id}>{s.name}</option>
              ))}
            </NativeSelect>
          </FormField>
          <FormField id="part-description" label={t('stock.fields.description')} className="sm:col-span-2">
            <Textarea rows={2} value={form.description} onChange={(e) => set('description', e.target.value)} />
          </FormField>
        </form>
        {formError && <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">{formError}</p>}
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>{t('common.cancel')}</Button>
          <Button type="submit" form="part-form" disabled={save.isPending}>
            {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('common.save')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
