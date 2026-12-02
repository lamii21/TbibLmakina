import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Loader2, Printer } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { FormField } from '@/components/FormField'
import { Input } from '@/components/ui/input'
import { equipmentApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { blobUrl, openInNewTab } from '@/lib/files'

export const LABELS_PER_SHEET = 21

interface PrintLabelsDialogProps {
  open: boolean
  equipmentIds: string[]
  onOpenChange: (open: boolean) => void
}

/**
 * Impression des étiquettes QR (EF-04) sur planche A4 Avery L7160 (3 × 7). La position de
 * départ permet de réutiliser une planche entamée, notamment pour une étiquette unique.
 */
export function PrintLabelsDialog({ open, equipmentIds, onOpenChange }: PrintLabelsDialogProps) {
  const { t } = useTranslation()
  const [startPosition, setStartPosition] = useState(1)
  const valid = Number.isInteger(startPosition) && startPosition >= 1 && startPosition <= LABELS_PER_SHEET

  const print = useMutation({
    mutationFn: () =>
      openInNewTab(async () => blobUrl(await equipmentApi.labels(equipmentIds, startPosition)), 'etiquettes-qr.pdf'),
    onSuccess: () => onOpenChange(false),
    onError: (error) => toast.error(errorMessage(error, t)),
  })

  const pages = Math.ceil((startPosition - 1 + equipmentIds.length) / LABELS_PER_SHEET)

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent closeLabel={t('common.close')}>
        <DialogHeader>
          <DialogTitle>{t('equipment.labels.title')}</DialogTitle>
          <DialogDescription>{t('equipment.labels.description', { count: equipmentIds.length })}</DialogDescription>
        </DialogHeader>
        <FormField
          id="labelStartPosition"
          label={t('equipment.labels.startPosition')}
          hint={t('equipment.labels.startPositionHint', { max: LABELS_PER_SHEET })}
          error={valid ? undefined : 'equipment.labels.startPositionInvalid'}
        >
          <Input
            type="number"
            min={1}
            max={LABELS_PER_SHEET}
            value={Number.isNaN(startPosition) ? '' : startPosition}
            onChange={(event) => setStartPosition(event.target.valueAsNumber)}
          />
        </FormField>
        {valid && <p className="text-sm text-muted-foreground">{t('equipment.labels.pages', { count: pages })}</p>}
        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            {t('common.cancel')}
          </Button>
          <Button variant="accent" disabled={!valid || print.isPending} onClick={() => print.mutate()}>
            {print.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Printer className="size-4" aria-hidden />}
            {t('equipment.labels.print')}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
