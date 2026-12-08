import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { stockApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatQuantity, inventoryGap, signedQuantity } from '@/lib/stock'
import type { Part } from '@/lib/types'
import { uuidV7 } from '@/lib/uuid'
import { cn } from '@/lib/utils'

/**
 * Inventaire d'une pièce (EF-31, STOCK_VALIDATE) : le magasinier saisit la quantité comptée,
 * l'écart avec le stock physique est affiché avant validation et devient un ajustement motivé.
 */
export function InventoryDialog({ part, onClose }: { part: Part; onClose: () => void }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const queryClient = useQueryClient()
  const [counted, setCounted] = useState('')
  const [reason, setReason] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [id] = useState(() => uuidV7())
  const gap = inventoryGap(counted, part.quantityOnHand)

  const save = useMutation({
    mutationFn: () => stockApi.adjustment({ id, partId: part.id, countedQuantity: gap! + part.quantityOnHand, reason: reason.trim() }),
    onSuccess: (result) => {
      void queryClient.invalidateQueries({ queryKey: ['parts'] })
      void queryClient.invalidateQueries({ queryKey: ['stock'] })
      toast.success(result.movement ? t('stock.inventory.saved') : t('stock.inventory.noGap'))
      onClose()
    },
    onError: (error) => setFormError(errorMessage(error, t)),
  })

  const countedError = gap === null ? 'stock.form.positiveOrZero' : undefined
  const reasonError = reason.trim() === '' ? 'validation.required' : undefined
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('stock.inventory.title', { reference: part.reference })}</DialogTitle>
          <DialogDescription>{t('stock.inventory.hint')}</DialogDescription>
        </DialogHeader>
        <form
          id="inventory-form"
          noValidate
          className="grid gap-3"
          onSubmit={(event) => {
            event.preventDefault()
            setSubmitted(true)
            if (!countedError && !reasonError) {
              setFormError(null)
              save.mutate()
            }
          }}
        >
          <p className="text-sm">
            {t('stock.inventory.onHand', { quantity: formatQuantity(part.quantityOnHand, part.unit, lang) })}
          </p>
          <FormField id="inventory-counted" label={t('stock.inventory.counted', { unit: part.unit })}
            error={submitted ? countedError : undefined} required>
            <Input inputMode="decimal" dir="ltr" autoFocus value={counted} onChange={(e) => setCounted(e.target.value)} />
          </FormField>
          {gap !== null && (
            <p role="status" className={cn('rounded-md p-2 text-sm font-medium',
              gap === 0 ? 'bg-muted' : gap < 0 ? 'bg-destructive/10 text-destructive' : 'bg-success/10 text-success')}>
              {gap === 0
                ? t('stock.inventory.noGapPreview')
                : t('stock.inventory.gap', { gap: `${signedQuantity(gap, lang)} ${part.unit}` })}
            </p>
          )}
          <FormField id="inventory-reason" label={t('stock.inventory.reason')} error={submitted ? reasonError : undefined} required>
            <Textarea rows={2} value={reason} onChange={(e) => setReason(e.target.value)} maxLength={1000} />
          </FormField>
        </form>
        {formError && <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">{formError}</p>}
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>{t('common.cancel')}</Button>
          <Button type="submit" form="inventory-form" disabled={save.isPending}>
            {save.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {t('stock.inventory.submit')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
