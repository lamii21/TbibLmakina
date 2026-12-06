import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowDown, ArrowUp, Plus, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { lockoutChecklistApi, type LockoutItemPayload } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { EQUIPMENT_FAMILIES, type EquipmentFamily, type LockoutChecklistItem } from '@/lib/types'
import { uuidV7 } from '@/lib/uuid'

type Row = LockoutItemPayload & { key: string }

const toRows = (items: LockoutChecklistItem[]): Row[] =>
  items.map((i) => ({ key: i.id, id: i.id, labelFr: i.labelFr, labelAr: i.labelAr, equipmentFamily: i.equipmentFamily, active: i.active }))

/**
 * Modèle de check-list de consignation (EI-07). Il est copié sur chaque OT d'un équipement de
 * criticité A à sa création : le modifier ne change pas les OT existants.
 */
export function LockoutChecklistPage() {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['lockout-checklist'], queryFn: lockoutChecklistApi.list })
  const [draft, setDraft] = useState<Row[] | null>(null)
  const [submitted, setSubmitted] = useState(false)
  const rows = draft ?? (query.data ? toRows(query.data) : [])

  const save = useMutation({
    mutationFn: () =>
      lockoutChecklistApi.replace(rows.map(({ id, labelFr, labelAr, equipmentFamily, active }) => ({
        id, labelFr: labelFr.trim(), labelAr: labelAr?.trim() || null, equipmentFamily, active,
      }))),
    onSuccess: (items) => {
      queryClient.setQueryData(['lockout-checklist'], items)
      setDraft(null)
      setSubmitted(false)
      toast.success(t('lockoutAdmin.saved'))
    },
    onError: (error) => toast.error(errorMessage(error, t)),
  })

  const update = (index: number, patch: Partial<Row>) => setDraft(rows.map((r, i) => (i === index ? { ...r, ...patch } : r)))
  const move = (index: number, delta: number) => {
    const next = [...rows]
    const [row] = next.splice(index, 1)
    next.splice(index + delta, 0, row!)
    setDraft(next)
  }
  const invalid = rows.length === 0 || rows.some((r) => !r.labelFr.trim())

  return (
    <div className="flex flex-col gap-4">
      <PageHeader title={t('lockoutAdmin.title')} description={t('lockoutAdmin.subtitle')} />
      {query.isError && <p role="alert" className="text-destructive">{errorMessage(query.error, t)}</p>}
      <Card>
        <CardContent className="flex flex-col gap-3 pt-6">
          <ol className="flex flex-col gap-3">
            {rows.map((row, index) => (
              <li key={row.key} className="grid gap-2 rounded-md border p-3 md:grid-cols-[auto_1fr_1fr_12rem_auto_auto]">
                <span className="self-center font-semibold">{index + 1}.</span>
                <Input aria-label={t('lockoutAdmin.labelFr', { index: index + 1 })} value={row.labelFr} maxLength={300}
                  aria-invalid={submitted && !row.labelFr.trim()} onChange={(e) => update(index, { labelFr: e.target.value })} />
                <Input aria-label={t('lockoutAdmin.labelAr', { index: index + 1 })} dir="rtl" lang="ar" value={row.labelAr ?? ''} maxLength={300}
                  onChange={(e) => update(index, { labelAr: e.target.value })} />
                <NativeSelect aria-label={t('lockoutAdmin.family', { index: index + 1 })} value={row.equipmentFamily ?? ''}
                  onChange={(e) => update(index, { equipmentFamily: (e.target.value || null) as EquipmentFamily | null })}>
                  <option value="">{t('failureCodes.allFamilies')}</option>
                  {EQUIPMENT_FAMILIES.map((f) => <option key={f} value={f}>{t(`equipment.family.${f}`)}</option>)}
                </NativeSelect>
                <label className="flex items-center gap-2 text-sm">
                  <Checkbox checked={row.active} onCheckedChange={(v) => update(index, { active: v === true })} />
                  {t('lockoutAdmin.active')}
                </label>
                <div className="flex gap-1">
                  <Button variant="ghost" size="sm" disabled={index === 0} aria-label={t('lockoutAdmin.up', { index: index + 1 })} onClick={() => move(index, -1)}>
                    <ArrowUp className="size-4" aria-hidden />
                  </Button>
                  <Button variant="ghost" size="sm" disabled={index === rows.length - 1} aria-label={t('lockoutAdmin.down', { index: index + 1 })} onClick={() => move(index, 1)}>
                    <ArrowDown className="size-4" aria-hidden />
                  </Button>
                  <Button variant="ghost" size="sm" className="text-destructive" aria-label={t('lockoutAdmin.remove', { index: index + 1 })}
                    onClick={() => setDraft(rows.filter((_, i) => i !== index))}>
                    <Trash2 className="size-4" aria-hidden />
                  </Button>
                </div>
              </li>
            ))}
          </ol>
          {submitted && invalid && <p className="text-sm text-destructive">{t('lockoutAdmin.invalid')}</p>}
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" disabled={rows.length >= 30} onClick={() => {
              const id = uuidV7()
              setDraft([...rows, { key: id, id, labelFr: '', labelAr: '', equipmentFamily: null, active: true }])
            }}>
              <Plus className="size-4" aria-hidden />
              {t('lockoutAdmin.add')}
            </Button>
            <Button disabled={!draft || save.isPending} onClick={() => {
              setSubmitted(true)
              if (!invalid) save.mutate()
            }}>
              {t('common.save')}
            </Button>
            {draft && <Button variant="ghost" onClick={() => { setDraft(null); setSubmitted(false) }}>{t('common.cancel')}</Button>}
          </div>
          <p className="text-xs text-muted-foreground">{t('lockoutAdmin.copyHint')}</p>
        </CardContent>
      </Card>
    </div>
  )
}
