import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { partsApi, purchaseRequestsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { parseDecimal } from '@/lib/stock'
import { uuidV7 } from '@/lib/uuid'

interface Props {
  part: { id: string; reference: string; unit: string }
  onClose: () => void
}

/**
 * Demande d'achat brouillon (EF-32, STOCK_WRITE). Quantité proposée = suggestion du point de
 * commande dynamique (EI-14) ; prix proposé = prix du fournisseur choisi pour cette pièce.
 */
export function PurchaseRequestDialog({ part, onClose }: Props) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const [id] = useState(() => uuidV7())
  const suppliers = useQuery({ queryKey: ['parts', 'suppliers', part.id], queryFn: () => partsApi.suppliers(part.id) })
  const reorder = useQuery({ queryKey: ['parts', 'reorder', part.id], queryFn: () => partsApi.reorderPoint(part.id) })
  const [supplierId, setSupplierId] = useState<string | null>(null)
  const [quantity, setQuantity] = useState<string | null>(null)
  const [price, setPrice] = useState<string | null>(null)
  const [notes, setNotes] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  // Valeurs par défaut tirées de l'API tant que l'utilisateur ne les a pas modifiées.
  const preferred = suppliers.data?.find((s) => s.preferred) ?? suppliers.data?.[0]
  const chosenSupplier = supplierId ?? preferred?.supplierId ?? ''
  const chosen = suppliers.data?.find((s) => s.supplierId === chosenSupplier)
  const quantityValue = quantity ?? (reorder.data && reorder.data.suggestedQuantity > 0 ? String(reorder.data.suggestedQuantity) : '')
  const priceValue = price ?? (chosen?.unitPrice != null ? String(chosen.unitPrice) : '')
  const parsedQuantity = parseDecimal(quantityValue)
  const parsedPrice = parseDecimal(priceValue)
  const quantityError = parsedQuantity === null || parsedQuantity <= 0 ? 'stock.form.positive' : undefined
  const priceError = priceValue.trim() !== '' && (parsedPrice === null || parsedPrice < 0) ? 'stock.form.positiveOrZero' : undefined

  const save = useMutation({
    mutationFn: () =>
      purchaseRequestsApi.create({
        id,
        partId: part.id,
        supplierId: chosenSupplier || null,
        quantity: parsedQuantity!,
        unitPrice: priceValue.trim() === '' ? null : parsedPrice,
        notes: notes.trim() || null,
      }),
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: ['parts'] })
      void queryClient.invalidateQueries({ queryKey: ['stock'] })
      void queryClient.invalidateQueries({ queryKey: ['purchase-requests'] })
      toast.success(t('stock.purchaseRequests.created', { number: created.number }))
      onClose()
    },
    onError: (error) => setFormError(errorMessage(error, t)),
  })

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('stock.purchaseRequests.createTitle', { reference: part.reference })}</DialogTitle>
          <DialogDescription>{t('stock.purchaseRequests.createHint')}</DialogDescription>
        </DialogHeader>
        <form
          id="purchase-request-form"
          noValidate
          className="grid gap-3 sm:grid-cols-2"
          onSubmit={(event) => {
            event.preventDefault()
            setSubmitted(true)
            if (!quantityError && !priceError) {
              setFormError(null)
              save.mutate()
            }
          }}
        >
          <FormField id="pr-supplier" label={t('stock.fields.supplier')} className="sm:col-span-2">
            <NativeSelect value={chosenSupplier} onChange={(e) => { setSupplierId(e.target.value); setPrice(null) }}>
              <option value="">{t('stock.form.noSupplier')}</option>
              {(suppliers.data ?? []).map((s) => (
                <option key={s.supplierId} value={s.supplierId}>{s.supplierName}</option>
              ))}
            </NativeSelect>
          </FormField>
          <FormField id="pr-quantity" label={t('stock.purchaseRequests.quantity', { unit: part.unit })}
            error={submitted ? quantityError : undefined}
            hint={reorder.data && reorder.data.suggestedQuantity > 0 ? t('stock.purchaseRequests.suggested') : undefined} required>
            <Input inputMode="decimal" dir="ltr" value={quantityValue} onChange={(e) => setQuantity(e.target.value)} />
          </FormField>
          <FormField id="pr-price" label={t('stock.purchaseRequests.unitPrice')} error={submitted ? priceError : undefined}>
            <Input inputMode="decimal" dir="ltr" value={priceValue} onChange={(e) => setPrice(e.target.value)} />
          </FormField>
          <FormField id="pr-notes" label={t('stock.purchaseRequests.notes')} className="sm:col-span-2">
            <Textarea rows={2} value={notes} onChange={(e) => setNotes(e.target.value)} maxLength={2000} />
          </FormField>
        </form>
        {formError && <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">{formError}</p>}
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>{t('common.cancel')}</Button>
          <Button type="submit" form="purchase-request-form" disabled={save.isPending}>
            {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('stock.purchaseRequests.create')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
