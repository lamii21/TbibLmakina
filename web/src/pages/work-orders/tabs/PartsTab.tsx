import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeftRight, Loader2, Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { toast } from 'sonner'
import { DataTable } from '@/components/DataTable'
import { FormField } from '@/components/FormField'
import { MovementTypeBadge } from '@/components/stock/StockBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { partsApi, workOrderPartsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime, formatMoney } from '@/lib/format'
import { formatQuantity, parseDecimal, signedQuantity } from '@/lib/stock'
import type { WorkOrderDetail, WorkOrderParts } from '@/lib/types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { uuidV7 } from '@/lib/uuid'
import { workOrderKey } from '../useWorkOrderMutation'

type PartAction = 'reserve' | 'issue' | 'giveBack' | 'transfer'

interface PartRef {
  partId: string
  reference: string
  name: string
  unit: string
}

const workOrderPartsKey = (id: string) => ['work-orders', 'parts', id] as const

/**
 * Onglet Pièces de l'OT (EF-31, EF-33) : réservation, sortie, retour et coût des pièces. Les
 * actions proposées viennent des capacités renvoyées par l'API (`can`), jamais d'une copie des règles.
 */
export function PartsTab({ detail }: { detail: WorkOrderDetail }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const id = detail.summary.id
  const query = useQuery({ queryKey: workOrderPartsKey(id), queryFn: () => workOrderPartsApi.list(id) })
  const [action, setAction] = useState<{ type: PartAction; part: PartRef | null } | null>(null)

  if (query.isPending) return <p className="text-muted-foreground">{t('common.loading')}</p>
  if (query.isError) return <p role="alert" className="text-destructive">{errorMessage(query.error, t)}</p>
  const data = query.data
  const can = data.can
  const costs = data.partsCost !== null

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        {costs ? (
          <p className="text-sm">
            {t('workOrders.parts.total')}{' '}
            <strong className="text-base" data-testid="parts-cost">{formatMoney(data.partsCost, lang)}</strong>
          </p>
        ) : <span />}
        {(can.reserve || can.issue) && (
          <Button variant="outline" onClick={() => setAction({ type: can.issue ? 'issue' : 'reserve', part: null })}>
            <Plus className="size-4" aria-hidden />
            {t('workOrders.parts.add')}
          </Button>
        )}
      </div>

      <Card>
        <DataTable
          caption={t('workOrders.tabs.parts')}
          columns={[
            {
              id: 'part',
              header: t('stock.fields.reference'),
              cell: (l) => (
                <div className="flex flex-col">
                  <Link to={`/stock/parts/${l.partId}`} className="font-medium underline"><bdi dir="ltr">{l.reference}</bdi></Link>
                  <span className="text-xs text-muted-foreground">{l.name}</span>
                </div>
              ),
            },
            { id: 'reserved', header: t('stock.fields.reserved'), className: 'whitespace-nowrap', cell: (l) => formatQuantity(l.quantityReserved, l.unit, lang) },
            { id: 'issued', header: t('workOrders.parts.issued'), className: 'whitespace-nowrap', cell: (l) => formatQuantity(l.quantityIssued, l.unit, lang) },
            { id: 'available', header: t('workOrders.parts.inStock'), className: 'whitespace-nowrap', cell: (l) => formatQuantity(l.quantityAvailable, l.unit, lang) },
            ...(costs
              ? [{
                  id: 'cost',
                  header: t('workOrders.parts.cost'),
                  className: 'whitespace-nowrap text-end',
                  headerClassName: 'text-end',
                  cell: (l: WorkOrderParts['lines'][number]) => formatMoney(l.cost, lang) || '—',
                }]
              : []),
            {
              id: 'actions',
              header: <span className="sr-only">{t('common.actions')}</span>,
              className: 'whitespace-nowrap text-end',
              cell: (l) => {
                const part: PartRef = { partId: l.partId, reference: l.reference, name: l.name, unit: l.unit }
                return (
                  <div className="flex flex-wrap justify-end gap-2">
                    {can.issue && (
                      <Button size="sm" variant="accent" onClick={() => setAction({ type: 'issue', part })}>
                        {t('workOrders.parts.actions.issue')}
                      </Button>
                    )}
                    {can.giveBack && l.quantityIssued > 0 && (
                      <Button size="sm" variant="outline" onClick={() => setAction({ type: 'giveBack', part })}>
                        {t('workOrders.parts.actions.giveBack')}
                      </Button>
                    )}
                    {can.reserve && (
                      <Button size="sm" variant="outline" onClick={() => setAction({ type: 'reserve', part })}>
                        {t('workOrders.parts.actions.reserve')}
                      </Button>
                    )}
                    {can.transfer && (
                      <Button size="sm" variant="outline" onClick={() => setAction({ type: 'transfer', part })}>
                        <ArrowLeftRight className="size-4" aria-hidden />
                        {t('workOrders.parts.actions.transfer')}
                      </Button>
                    )}
                  </div>
                )
              },
            },
          ]}
          rows={data.lines}
          getRowId={(l) => l.partId}
          emptyMessage={t('workOrders.parts.empty')}
        />
      </Card>

      <Card>
        <CardHeader><CardTitle className="text-base">{t('workOrders.parts.movements')}</CardTitle></CardHeader>
        <CardContent>
          {data.movements.length === 0 ? (
            <p className="text-sm text-muted-foreground">{t('stock.movements.empty')}</p>
          ) : (
            <ul className="flex flex-col divide-y text-sm">
              {data.movements.map((m) => (
                <li key={m.id} className="flex flex-wrap items-center justify-between gap-2 py-2">
                  <span className="flex flex-wrap items-center gap-2">
                    <MovementTypeBadge type={m.type} />
                    <bdi dir="ltr" className="font-mono">{m.partReference}</bdi>
                    <bdi dir="ltr">{signedQuantity(m.signedQuantity, lang)}</bdi>
                  </span>
                  <span className="text-muted-foreground">
                    {m.performedBy?.name ?? t('stock.systemActor')} · {formatDateTime(m.occurredAt, lang)}
                    {costs && <> · {formatMoney(Math.abs(m.value), lang)}</>}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </CardContent>
      </Card>

      {action && (
        <PartActionDialog
          workOrder={detail}
          parts={data}
          action={action.type}
          part={action.part}
          onClose={() => setAction(null)}
        />
      )}
    </div>
  )
}

interface DialogProps {
  workOrder: WorkOrderDetail
  parts: WorkOrderParts
  action: PartAction
  part: PartRef | null
  onClose: () => void
}

/** Réserver, sortir, retourner ou transférer une quantité ; sans pièce fournie, on la choisit d'abord. */
function PartActionDialog({ workOrder, parts, action: initialAction, part: initialPart, onClose }: DialogProps) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const queryClient = useQueryClient()
  const id = workOrder.summary.id
  const [action, setAction] = useState<PartAction>(initialAction)
  const [part, setPart] = useState<PartRef | null>(initialPart)
  const line = part ? parts.lines.find((l) => l.partId === part.partId) : undefined
  const [quantity, setQuantity] = useState(() =>
    initialAction === 'reserve' && line ? String(line.quantityReserved) : '')
  const [reason, setReason] = useState('')
  const [fromWorkOrderId, setFromWorkOrderId] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [movementId] = useState(() => uuidV7())

  const sources = useQuery({
    queryKey: ['parts', 'reservations', part?.partId],
    queryFn: () => partsApi.reservations(part!.partId),
    enabled: action === 'transfer' && part !== null,
  })
  const otherReservations = (sources.data ?? []).filter((r) => r.workOrderId !== id)

  const parsed = parseDecimal(quantity)
  const errors = {
    part: part === null ? 'workOrders.parts.choosePart' : undefined,
    quantity: parsed === null || parsed < 0 || (action !== 'reserve' && parsed === 0) ? 'stock.form.positive' : undefined,
    reason: action === 'transfer' && reason.trim() === '' ? 'validation.required' : undefined,
    from: action === 'transfer' && fromWorkOrderId === '' ? 'validation.required' : undefined,
  }
  const invalid = Object.values(errors).some(Boolean)

  const save = useMutation({
    mutationFn: async () => {
      const p = part!
      switch (action) {
        case 'reserve':
          return workOrderPartsApi.reserve(id, p.partId, parsed!)
        case 'transfer':
          return workOrderPartsApi.transfer(id, p.partId, fromWorkOrderId, parsed!, reason.trim())
        case 'issue':
          return workOrderPartsApi.issue(id, { id: movementId, partId: p.partId, quantity: parsed!, reason: reason.trim() || null })
        case 'giveBack':
          return workOrderPartsApi.giveBack(id, { id: movementId, partId: p.partId, quantity: parsed!, reason: reason.trim() || null })
      }
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: workOrderPartsKey(id) })
      void queryClient.invalidateQueries({ queryKey: workOrderKey(id) })
      void queryClient.invalidateQueries({ queryKey: ['parts'] })
      void queryClient.invalidateQueries({ queryKey: ['stock'] })
      toast.success(t(`workOrders.parts.done.${action}`))
      onClose()
    },
    onError: (error) => setFormError(errorMessage(error, t)),
  })

  const availableActions = (['issue', 'reserve'] as const).filter((a) => parts.can[a])
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t(`workOrders.parts.titles.${action}`)}</DialogTitle>
          <DialogDescription>
            {part ? (
              <><bdi dir="ltr" className="font-mono">{part.reference}</bdi> — {part.name}</>
            ) : t('workOrders.parts.pickHint')}
          </DialogDescription>
        </DialogHeader>
        <form
          id="part-action-form"
          noValidate
          className="grid gap-3"
          onSubmit={(event) => {
            event.preventDefault()
            setSubmitted(true)
            if (!invalid) {
              setFormError(null)
              save.mutate()
            }
          }}
        >
          {initialPart === null && (
            <>
              {availableActions.length > 1 && (
                <fieldset className="flex gap-4 text-sm">
                  <legend className="sr-only">{t('workOrders.parts.actionLabel')}</legend>
                  {availableActions.map((a) => (
                    <label key={a} className="flex items-center gap-2">
                      <input type="radio" name="part-action" value={a} checked={action === a} onChange={() => setAction(a)} />
                      {t(`workOrders.parts.actions.${a}`)}
                    </label>
                  ))}
                </fieldset>
              )}
              <PartPicker
                equipmentId={workOrder.summary.equipment.id}
                selected={part}
                onSelect={setPart}
                error={submitted ? errors.part : undefined}
              />
            </>
          )}
          {action === 'transfer' && part && (
            <FormField id="transfer-from" label={t('workOrders.parts.transferFrom')} error={submitted ? errors.from : undefined} required
              hint={sources.isSuccess && otherReservations.length === 0 ? t('workOrders.parts.noOtherReservation') : undefined}>
              <NativeSelect value={fromWorkOrderId} onChange={(e) => setFromWorkOrderId(e.target.value)}>
                <option value="">{t('workOrders.parts.chooseSource')}</option>
                {otherReservations.map((r) => (
                  <option key={r.workOrderId} value={r.workOrderId}>
                    {`${r.number} · ${r.equipmentCode} · ${formatQuantity(r.quantityReserved, part.unit, lang)}`}
                  </option>
                ))}
              </NativeSelect>
            </FormField>
          )}
          <FormField
            id="part-action-quantity"
            label={t('workOrders.parts.quantity', { unit: part?.unit ?? '' })}
            error={submitted ? errors.quantity : undefined}
            hint={line ? t('workOrders.parts.lineHint', {
              reserved: formatQuantity(line.quantityReserved, line.unit, lang),
              issued: formatQuantity(line.quantityIssued, line.unit, lang),
              available: formatQuantity(line.quantityAvailable, line.unit, lang),
            }) : undefined}
            required
          >
            <Input inputMode="decimal" dir="ltr" autoFocus={initialPart !== null} value={quantity} onChange={(e) => setQuantity(e.target.value)} />
          </FormField>
          {action !== 'reserve' && (
            <FormField id="part-action-reason" label={t(action === 'transfer' ? 'workOrders.parts.transferReason' : 'workOrders.parts.note')}
              error={submitted ? errors.reason : undefined} required={action === 'transfer'}>
              <Input value={reason} onChange={(e) => setReason(e.target.value)} maxLength={1000} />
            </FormField>
          )}
        </form>
        {formError && <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">{formError}</p>}
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>{t('common.cancel')}</Button>
          <Button type="submit" form="part-action-form" variant="accent" disabled={save.isPending}>
            {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t(`workOrders.parts.actions.${action}`)}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}

/** Choix d'une pièce : les pièces compatibles avec l'équipement d'abord, puis la recherche dans le catalogue. */
function PartPicker({ equipmentId, selected, onSelect, error }: {
  equipmentId: string
  selected: PartRef | null
  onSelect: (part: PartRef) => void
  error?: string
}) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const [search, setSearch] = useState('')
  const q = useDebouncedValue(search.trim(), 300)
  const compatible = useQuery({ queryKey: ['parts', 'equipment-parts', equipmentId], queryFn: () => partsApi.forEquipment(equipmentId) })
  const results = useQuery({
    queryKey: ['parts', 'list', { q, picker: true }],
    queryFn: () => partsApi.search({ q, page: 0, size: 8, sort: 'reference,asc' }),
    enabled: q.length >= 2,
  })
  const options: (PartRef & { available: number; compatible: boolean })[] = q.length >= 2
    ? (results.data?.content ?? []).map((p) => ({
        partId: p.id, reference: p.reference, name: p.name, unit: p.unit, available: p.quantityAvailable,
        compatible: (compatible.data ?? []).some((c) => c.id === p.id),
      }))
    : (compatible.data ?? []).map((p) => ({
        partId: p.id, reference: p.reference, name: p.name, unit: p.unit, available: p.quantityAvailable, compatible: true,
      }))

  return (
    <div className="flex flex-col gap-2">
      <FormField id="part-picker-search" label={t('workOrders.parts.searchPart')} error={error} hint={t('workOrders.parts.compatibleFirst')}>
        <Input type="search" value={search} onChange={(e) => setSearch(e.target.value)} autoFocus />
      </FormField>
      <ul className="flex max-h-56 flex-col divide-y overflow-y-auto rounded-md border" role="listbox" aria-label={t('workOrders.parts.searchPart')}>
        {options.length === 0 && <li className="p-2 text-sm text-muted-foreground">{t('workOrders.parts.noPart')}</li>}
        {options.map((o) => (
          <li key={o.partId} role="option" aria-selected={selected?.partId === o.partId}>
            <button
              type="button"
              className={`flex w-full items-center justify-between gap-2 p-2 text-start text-sm hover:bg-muted ${selected?.partId === o.partId ? 'bg-accent/15' : ''}`}
              onClick={() => onSelect(o)}
            >
              <span>
                <bdi dir="ltr" className="font-mono">{o.reference}</bdi> — {o.name}
                {o.compatible && <span className="ms-2 text-xs text-success">{t('workOrders.parts.compatible')}</span>}
              </span>
              <span className="text-xs text-muted-foreground">{formatQuantity(o.available, o.unit, lang)}</span>
            </button>
          </li>
        ))}
      </ul>
    </div>
  )
}
