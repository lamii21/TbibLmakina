import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { workOrdersApi, type TransitionPayload } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { fromDateTimeLocalValue, toDateTimeLocalValue } from '@/lib/format'
import { ApiError } from '@/lib/http'
import { transitionNeeds } from '@/lib/interventions'
import type { WorkOrderDetail, WorkOrderStatus, WorkOrderSummary } from '@/lib/types'

export interface PendingTransition {
  order: WorkOrderSummary
  to: WorkOrderStatus
}

interface TransitionDialogProps {
  pending: PendingTransition | null
  onClose: () => void
  onDone: (detail: WorkOrderDetail) => void
  /** Consignation exigée (422 LOCKOUT_REQUIRED) : ouvrir l'onglet de consignation de l'OT. */
  onLockoutRequired?: (order: WorkOrderSummary) => void
}

/**
 * Confirmation d'un changement de statut d'OT, avec les champs qu'exige la transition
 * (ADR 0009) : commentaire pour l'annulation et la réouverture, heure de remise en marche au
 * passage « Terminé », case « la machine est de nouveau à l'arrêt » à la réouverture.
 */
export function TransitionDialog({ pending, onClose, onDone, onLockoutRequired }: TransitionDialogProps) {
  return (
    <Dialog open={pending !== null} onOpenChange={(open) => !open && onClose()}>
      {pending && (
        <TransitionForm
          key={`${pending.order.id}-${pending.to}`}
          pending={pending}
          onClose={onClose}
          onDone={onDone}
          onLockoutRequired={onLockoutRequired}
        />
      )}
    </Dialog>
  )
}

function TransitionForm({ pending, onClose, onDone, onLockoutRequired }: TransitionDialogProps & {
  pending: PendingTransition
}) {
  const { t } = useTranslation()
  const { order, to } = pending
  const needs = transitionNeeds(order, to)
  const [comment, setComment] = useState('')
  const [restartedAt, setRestartedAt] = useState(() => toDateTimeLocalValue(new Date()))
  const [stoppedAgain, setStoppedAgain] = useState(false)
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const mutation = useMutation({
    mutationFn: (payload: TransitionPayload) => workOrdersApi.transition(order.id, payload),
    onSuccess: onDone,
    onError: (error) => {
      if (error instanceof ApiError && error.code === 'LOCKOUT_REQUIRED' && onLockoutRequired) {
        onLockoutRequired(order)
        return
      }
      setFormError(errorMessage(error, t))
    },
  })

  const commentMissing = needs.comment && comment.trim() === ''
  const restartMissing = needs.restartTime && restartedAt === ''

  const submit = (event: React.FormEvent) => {
    event.preventDefault()
    setSubmitted(true)
    if (commentMissing || restartMissing) return
    setFormError(null)
    mutation.mutate({
      to,
      version: order.version,
      comment: comment.trim() || undefined,
      machineRestartedAt: needs.restartTime ? fromDateTimeLocalValue(restartedAt) : undefined,
      machineStoppedAgain: needs.stoppedAgain ? stoppedAgain : undefined,
    })
  }

  const titleKey = needs.stoppedAgain ? 'workOrders.transition.reopenTitle' : 'workOrders.transition.title'

  return (
    <DialogContent closeLabel={t('common.close')}>
      <DialogHeader>
        <DialogTitle>
          {t(titleKey, { number: order.number, status: t(`workOrders.status.${to}`) })}
        </DialogTitle>
        <DialogDescription>{t(`workOrders.transition.hint.${to}`, { defaultValue: '' })}</DialogDescription>
      </DialogHeader>
      <form id="transition-form" noValidate onSubmit={submit} className="flex flex-col gap-4">
        {needs.restartTime && (
          <FormField
            id="machineRestartedAt"
            label={t('workOrders.transition.restartedAt')}
            hint={t('workOrders.transition.restartedAtHint')}
            error={submitted && restartMissing ? 'validation.required' : undefined}
            required
          >
            <Input type="datetime-local" value={restartedAt} onChange={(e) => setRestartedAt(e.target.value)} />
          </FormField>
        )}
        {needs.comment && (
          <FormField
            id="transitionComment"
            label={t('workOrders.transition.comment')}
            error={submitted && commentMissing ? 'validation.required' : undefined}
            required
          >
            <Textarea value={comment} maxLength={2000} onChange={(e) => setComment(e.target.value)} />
          </FormField>
        )}
        {needs.stoppedAgain && (
          <label className="flex items-start gap-2 text-sm">
            <Checkbox
              checked={stoppedAgain}
              onCheckedChange={(value) => setStoppedAgain(value === true)}
              aria-describedby="stoppedAgainHint"
            />
            <span>
              <span className="font-medium">{t('workOrders.transition.stoppedAgain')}</span>
              <span id="stoppedAgainHint" className="block text-muted-foreground">
                {t('workOrders.transition.stoppedAgainHint')}
              </span>
            </span>
          </label>
        )}
        {formError && (
          <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">
            {formError}
          </p>
        )}
      </form>
      <DialogFooter>
        <Button variant="outline" onClick={onClose}>
          {t('common.cancel')}
        </Button>
        <Button type="submit" form="transition-form" disabled={mutation.isPending}>
          {mutation.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
          {t('workOrders.transition.confirm')}
        </Button>
      </DialogFooter>
    </DialogContent>
  )
}
