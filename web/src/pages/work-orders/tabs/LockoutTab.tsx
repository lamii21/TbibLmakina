import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Camera, CheckCircle2, Loader2, Lock, ShieldCheck } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { AttachmentThumb } from '@/components/interventions/AttachmentThumb'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import { workOrdersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime } from '@/lib/format'
import { localizedLabel } from '@/lib/interventions'
import type { WorkOrderDetail } from '@/lib/types'
import type { WorkOrderRights } from '../WorkOrderDetailPage'
import { workOrderKey } from '../useWorkOrderMutation'

/**
 * Consignation de sécurité (EI-07, ADR 0009) : sur un équipement de criticité A, l'OT ne peut
 * pas démarrer tant que toutes les étapes ne sont pas cochées avec une photo de preuve.
 */
export function LockoutTab({ detail, rights }: { detail: WorkOrderDetail; rights: WorkOrderRights }) {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  const order = detail.summary
  const lockout = detail.lockout
  const lang = i18n.resolvedLanguage
  const editable = rights.execute && !lockout.completed && (order.status === 'NEW' || order.status === 'PLANNED')
  const proofs = detail.attachments.filter((a) => a.kind === 'LOTO_PROOF')
  const allChecked = lockout.steps.length > 0 && lockout.steps.every((s) => s.checkedAt)

  const refresh = () => queryClient.invalidateQueries({ queryKey: workOrderKey(order.id) })
  const onError = (error: unknown) => toast.error(errorMessage(error, t))
  const check = useMutation({
    mutationFn: ({ stepId, checked }: { stepId: string; checked: boolean }) =>
      workOrdersApi.checkLockoutStep(order.id, stepId, checked),
    onSuccess: refresh,
    onError,
  })
  const proof = useMutation({
    mutationFn: (file: File) => workOrdersApi.upload(order.id, file, 'LOTO_PROOF'),
    onSuccess: () => {
      toast.success(t('workOrders.lockout.proofAdded'))
      void refresh()
    },
    onError,
  })
  const complete = useMutation({
    mutationFn: () => workOrdersApi.completeLockout(order.id),
    onSuccess: () => {
      toast.success(t('workOrders.lockout.completedToast'))
      void refresh()
      void queryClient.invalidateQueries({ queryKey: ['work-orders'] })
    },
    onError,
  })

  if (!lockout.required) {
    return (
      <Card>
        <CardContent className="flex items-center gap-3 pt-6 text-sm text-muted-foreground">
          <ShieldCheck className="size-6" aria-hidden />
          {t('workOrders.lockout.notRequired')}
        </CardContent>
      </Card>
    )
  }

  return (
    <Card>
      <CardContent className="flex flex-col gap-4 pt-6">
        {lockout.completed ? (
          <p role="status" className="flex items-center gap-2 rounded-md bg-success/10 p-3 text-sm font-medium text-success">
            <CheckCircle2 className="size-5" aria-hidden />
            {t('workOrders.lockout.completedBy', {
              name: lockout.completedBy?.name ?? '',
              date: formatDateTime(lockout.completedAt, lang),
            })}
          </p>
        ) : (
          <p className="flex items-center gap-2 rounded-md bg-accent/10 p-3 text-sm font-medium">
            <Lock className="size-5 text-brand-orange" aria-hidden />
            {t('workOrders.lockout.blocking')}
          </p>
        )}

        <ol className="flex flex-col gap-2">
          {lockout.steps.map((step, index) => (
            <li key={step.id} className="flex items-start gap-3 rounded-md border p-3">
              <Checkbox
                id={`step-${step.id}`}
                checked={!!step.checkedAt}
                disabled={!editable || check.isPending}
                onCheckedChange={(value) => check.mutate({ stepId: step.id, checked: value === true })}
                className="mt-0.5 size-6"
              />
              <label htmlFor={`step-${step.id}`} className="flex flex-col text-sm">
                <span className="font-medium">
                  {index + 1}. {localizedLabel(step.labelFr, step.labelAr, lang)}
                </span>
                {step.checkedAt && (
                  <span className="text-xs text-muted-foreground">
                    {t('workOrders.lockout.checkedBy', { name: step.checkedBy?.name ?? '', date: formatDateTime(step.checkedAt, lang) })}
                  </span>
                )}
              </label>
            </li>
          ))}
        </ol>

        <div className="flex flex-col gap-2">
          <h2 className="font-semibold">{t('workOrders.lockout.proof')}</h2>
          {proofs.length === 0 && <p className="text-sm text-muted-foreground">{t('workOrders.lockout.noProof')}</p>}
          {proofs.length > 0 && (
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {proofs.map((attachment) => (
                <AttachmentThumb key={attachment.id} attachment={attachment}
                  label={formatDateTime(attachment.createdAt, lang)}
                  loadUrl={() => workOrdersApi.attachmentUrl(order.id, attachment.id)} />
              ))}
            </div>
          )}
          {editable && (
            <label className="inline-flex h-10 w-fit cursor-pointer items-center gap-2 rounded-md border bg-card px-4 text-sm font-medium hover:bg-muted focus-within:ring-2 focus-within:ring-ring">
              {proof.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Camera className="size-4" aria-hidden />}
              {t('workOrders.lockout.addProof')}
              <input type="file" accept="image/jpeg,image/png,image/webp" capture="environment" className="sr-only"
                onChange={(event) => {
                  const file = event.target.files?.[0]
                  if (file) proof.mutate(file)
                  event.target.value = ''
                }} />
            </label>
          )}
        </div>

        {editable && (
          <div className="flex flex-col gap-1">
            <Button
              variant="accent"
              className="w-fit"
              disabled={!allChecked || proofs.length === 0 || complete.isPending}
              onClick={() => complete.mutate()}
            >
              <ShieldCheck className="size-4" aria-hidden />
              {t('workOrders.lockout.complete')}
            </Button>
            {(!allChecked || proofs.length === 0) && (
              <p className="text-xs text-muted-foreground">{t('workOrders.lockout.completeHint')}</p>
            )}
          </div>
        )}
      </CardContent>
    </Card>
  )
}
