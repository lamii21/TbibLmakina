import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { DataTable, type DataTableColumn } from '@/components/DataTable'
import { FormField } from '@/components/FormField'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { failureCodesApi, type FailureCodePayload } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { EQUIPMENT_FAMILIES, FAILURE_CODE_TYPES, type EquipmentFamily, type FailureCode, type FailureCodeType } from '@/lib/types'

const CODE_PATTERN = /^[A-Za-z0-9._-]+$/

/** Codes de panne symptôme / cause / remède (EF-18), référentiel géré par l'administrateur. */
export function FailureCodesPage() {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const [type, setType] = useState<FailureCodeType | ''>('')
  const [editing, setEditing] = useState<FailureCode | 'new' | null>(null)
  const [toDelete, setToDelete] = useState<FailureCode | null>(null)
  const query = useQuery({ queryKey: ['failure-codes'], queryFn: () => failureCodesApi.list() })
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['failure-codes'] })

  const remove = useMutation({
    mutationFn: (code: FailureCode) => failureCodesApi.remove(code.id),
    onSuccess: () => {
      toast.success(t('failureCodes.deleted'))
      setToDelete(null)
      void refresh()
    },
    onError: (error) => toast.error(errorMessage(error, t)),
  })

  const rows = (query.data ?? []).filter((c) => !type || c.type === type)
  const columns: DataTableColumn<FailureCode>[] = [
    { id: 'type', header: t('failureCodes.type'), cell: (c) => t(`failureCodes.types.${c.type}`) },
    { id: 'code', header: t('failureCodes.code'), className: 'font-medium', cell: (c) => <span dir="ltr">{c.code}</span> },
    { id: 'labelFr', header: t('failureCodes.labelFr'), cell: (c) => c.labelFr },
    { id: 'labelAr', header: t('failureCodes.labelAr'), cell: (c) => <span dir="rtl">{c.labelAr}</span> },
    { id: 'family', header: t('failureCodes.family'), cell: (c) => (c.equipmentFamily ? t(`equipment.family.${c.equipmentFamily}`) : t('failureCodes.allFamilies')) },
    {
      id: 'actions',
      header: t('common.actions'),
      headerClassName: 'text-end',
      cell: (c) => (
        <div className="flex justify-end gap-1">
          <Button variant="ghost" size="sm" aria-label={t('failureCodes.edit', { code: c.code })} onClick={() => setEditing(c)}>
            <Pencil className="size-4" aria-hidden />
          </Button>
          <Button variant="ghost" size="sm" className="text-destructive" aria-label={t('failureCodes.delete', { code: c.code })} onClick={() => setToDelete(c)}>
            <Trash2 className="size-4" aria-hidden />
          </Button>
        </div>
      ),
    },
  ]

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('failureCodes.title')}
        description={t('failureCodes.subtitle')}
        actions={
          <Button variant="accent" onClick={() => setEditing('new')}>
            <Plus className="size-4" aria-hidden />
            {t('failureCodes.create')}
          </Button>
        }
      />
      <Card>
        <CardContent className="pt-6">
          <NativeSelect className="max-w-[14rem]" aria-label={t('failureCodes.filterType')} value={type}
            onChange={(e) => setType(e.target.value as FailureCodeType | '')}>
            <option value="">{t('failureCodes.allTypes')}</option>
            {FAILURE_CODE_TYPES.map((value) => <option key={value} value={value}>{t(`failureCodes.types.${value}`)}</option>)}
          </NativeSelect>
        </CardContent>
        <DataTable
          caption={t('failureCodes.title')}
          columns={columns}
          rows={query.data ? rows : undefined}
          getRowId={(c) => c.id}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={t('failureCodes.empty')}
        />
      </Card>
      {editing && (
        <FailureCodeDialog
          code={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={() => {
            toast.success(t('failureCodes.saved'))
            setEditing(null)
            void refresh()
          }}
        />
      )}
      <ConfirmDialog
        open={toDelete !== null}
        title={t('failureCodes.deleteTitle')}
        description={t('failureCodes.deleteConfirm', { code: toDelete?.code ?? '' })}
        confirmLabel={t('common.delete')}
        pending={remove.isPending}
        onOpenChange={(open) => !open && setToDelete(null)}
        onConfirm={() => toDelete && remove.mutate(toDelete)}
      />
    </div>
  )
}

function FailureCodeDialog({ code, onClose, onSaved }: { code: FailureCode | null; onClose: () => void; onSaved: () => void }) {
  const { t } = useTranslation()
  const [type, setType] = useState<FailureCodeType>(code?.type ?? 'SYMPTOM')
  const [value, setValue] = useState(code?.code ?? '')
  const [labelFr, setLabelFr] = useState(code?.labelFr ?? '')
  const [labelAr, setLabelAr] = useState(code?.labelAr ?? '')
  const [family, setFamily] = useState<EquipmentFamily | ''>(code?.equipmentFamily ?? '')
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const save = useMutation({
    mutationFn: () => {
      const payload: FailureCodePayload = {
        type,
        code: value.trim(),
        labelFr: labelFr.trim(),
        labelAr: labelAr.trim() || null,
        equipmentFamily: family || null,
        version: code?.version,
      }
      return code ? failureCodesApi.update(code.id, payload) : failureCodesApi.create(payload)
    },
    onSuccess: onSaved,
    onError: (error) => setFormError(errorMessage(error, t)),
  })
  const codeError = !value.trim() ? 'validation.required' : !CODE_PATTERN.test(value.trim()) ? 'validation.code' : undefined

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{code ? t('failureCodes.editTitle') : t('failureCodes.create')}</DialogTitle>
        </DialogHeader>
        <form id="fc-form" noValidate className="grid gap-4 sm:grid-cols-2" onSubmit={(event) => {
          event.preventDefault()
          setSubmitted(true)
          if (!codeError && labelFr.trim()) {
            setFormError(null)
            save.mutate()
          }
        }}>
          <FormField id="fcType" label={t('failureCodes.type')} required>
            <NativeSelect value={type} disabled={!!code} onChange={(e) => setType(e.target.value as FailureCodeType)}>
              {FAILURE_CODE_TYPES.map((v) => <option key={v} value={v}>{t(`failureCodes.types.${v}`)}</option>)}
            </NativeSelect>
          </FormField>
          <FormField id="fcCode" label={t('failureCodes.code')} error={submitted ? codeError : undefined} required>
            <Input dir="ltr" maxLength={32} value={value} onChange={(e) => setValue(e.target.value.toUpperCase())} />
          </FormField>
          <FormField id="fcLabelFr" label={t('failureCodes.labelFr')} className="sm:col-span-2"
            error={submitted && !labelFr.trim() ? 'validation.required' : undefined} required>
            <Input maxLength={200} value={labelFr} onChange={(e) => setLabelFr(e.target.value)} />
          </FormField>
          <FormField id="fcLabelAr" label={t('failureCodes.labelAr')} className="sm:col-span-2">
            <Input dir="rtl" lang="ar" maxLength={200} value={labelAr} onChange={(e) => setLabelAr(e.target.value)} />
          </FormField>
          <FormField id="fcFamily" label={t('failureCodes.family')} className="sm:col-span-2">
            <NativeSelect value={family} onChange={(e) => setFamily(e.target.value as EquipmentFamily | '')}>
              <option value="">{t('failureCodes.allFamilies')}</option>
              {EQUIPMENT_FAMILIES.map((f) => <option key={f} value={f}>{t(`equipment.family.${f}`)}</option>)}
            </NativeSelect>
          </FormField>
          {formError && <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive sm:col-span-2">{formError}</p>}
        </form>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>{t('common.cancel')}</Button>
          <Button type="submit" form="fc-form" disabled={save.isPending}>{t('common.save')}</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
