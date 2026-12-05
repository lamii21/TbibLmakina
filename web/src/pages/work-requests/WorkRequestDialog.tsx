import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { Check, ClipboardPlus, Loader2, OctagonX, X } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { FormField } from '@/components/FormField'
import { AttachmentThumb } from '@/components/interventions/AttachmentThumb'
import { PriorityBadge, WorkRequestStatusBadge } from '@/components/interventions/InterventionBadges'
import { EquipmentStatusBadge } from '@/components/equipment/EquipmentStatusBadge'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { Textarea } from '@/components/ui/textarea'
import { techniciansApi, workRequestsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime, fromDateTimeLocalValue } from '@/lib/format'
import { MANUAL_WORK_ORDER_TYPES, PRIORITIES, type Priority, type WorkOrderType, type WorkRequest } from '@/lib/types'
import { TechnicianPicker } from './TechnicianPicker'

type Mode = 'view' | 'reject' | 'convert'

interface WorkRequestDialogProps {
  requestId: string | null
  onClose: () => void
  onChanged: (request: WorkRequest) => void
}

/** Traitement d'une DI par le responsable (EF-11, EF-12) : valider, rejeter avec motif, transformer en OT. */
export function WorkRequestDialog({ requestId, onClose, onChanged }: WorkRequestDialogProps) {
  return (
    <Dialog open={requestId !== null} onOpenChange={(open) => !open && onClose()}>
      {requestId && <WorkRequestPanel key={requestId} requestId={requestId} onClose={onClose} onChanged={onChanged} />}
    </Dialog>
  )
}

function WorkRequestPanel({ requestId, onClose, onChanged }: WorkRequestDialogProps & { requestId: string }) {
  const { t, i18n } = useTranslation()
  const { hasPermission } = useAuth()
  const [mode, setMode] = useState<Mode>('view')
  const [reason, setReason] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [type, setType] = useState<WorkOrderType>('CORRECTIVE')
  const [priority, setPriority] = useState<Priority | ''>('')
  const [plannedStart, setPlannedStart] = useState('')
  const [estimatedMinutes, setEstimatedMinutes] = useState('')
  const [technicianIds, setTechnicianIds] = useState<string[]>([])
  const [lead, setLead] = useState<string | null>(null)

  const query = useQuery({ queryKey: ['work-requests', 'detail', requestId], queryFn: () => workRequestsApi.get(requestId) })
  const photos = useQuery({
    queryKey: ['work-requests', 'photos', requestId],
    queryFn: () => workRequestsApi.photos(requestId),
    enabled: (query.data?.photoCount ?? 0) > 0,
  })
  const canValidate = hasPermission('WORK_REQUEST_VALIDATE')
  const canConvert = canValidate && hasPermission('WORK_ORDER_CREATE')
  const technicians = useQuery({ queryKey: ['technicians'], queryFn: techniciansApi.list, enabled: mode === 'convert' })

  const onSuccess = (updated: WorkRequest) => {
    setMode('view')
    onChanged(updated)
  }
  const onError = (error: unknown) => setFormError(errorMessage(error, t))
  const accept = useMutation({
    mutationFn: (request: WorkRequest) => workRequestsApi.accept(request.id, request.version),
    onSuccess,
    onError,
  })
  const reject = useMutation({
    mutationFn: (request: WorkRequest) => workRequestsApi.reject(request.id, request.version, reason.trim()),
    onSuccess,
    onError,
  })
  const convert = useMutation({
    mutationFn: (request: WorkRequest) =>
      workRequestsApi.convert(request.id, {
        type,
        priority: priority || undefined,
        plannedStart: plannedStart ? fromDateTimeLocalValue(plannedStart) : null,
        estimatedMinutes: estimatedMinutes ? Number(estimatedMinutes) : null,
        technicianIds,
        leadTechnicianId: lead,
        version: request.version,
      }),
    onSuccess,
    onError,
  })

  const request = query.data
  const pending = accept.isPending || reject.isPending || convert.isPending
  const reviewable = request && (request.status === 'NEW' || request.status === 'ACCEPTED')
  const minutesInvalid = estimatedMinutes !== '' && !(Number(estimatedMinutes) > 0 && Number.isInteger(Number(estimatedMinutes)))

  return (
    <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto" closeLabel={t('common.close')}>
      <DialogHeader>
        <DialogTitle>{request ? t('workRequests.dialogTitle', { number: request.number }) : t('common.loading')}</DialogTitle>
        <DialogDescription>{t('workRequests.dialogHint')}</DialogDescription>
      </DialogHeader>

      {query.isError && <p role="alert" className="text-destructive">{errorMessage(query.error, t)}</p>}
      {request && (
        <div className="flex flex-col gap-4">
          <div className="flex flex-wrap items-center gap-2">
            <WorkRequestStatusBadge status={request.status} />
            <PriorityBadge priority={request.urgency} />
            {request.equipmentStopped && (
              <span className="inline-flex items-center gap-1 text-sm font-semibold text-destructive">
                <OctagonX className="size-4" aria-hidden />
                {t('workRequests.machineStopped')}
              </span>
            )}
          </div>
          <dl className="grid gap-x-4 gap-y-1 text-sm sm:grid-cols-[auto_1fr]">
            <dt className="text-muted-foreground">{t('workRequests.fields.equipment')}</dt>
            <dd className="flex flex-wrap items-center gap-2">
              <Link to={`/equipment/${request.equipment.id}`} className="font-medium underline">
                <span dir="ltr">{request.equipment.code}</span> — {request.equipment.name}
              </Link>
              <EquipmentStatusBadge status={request.equipment.status} />
            </dd>
            <dt className="text-muted-foreground">{t('workRequests.fields.requestedBy')}</dt>
            <dd>{request.requestedBy.name}</dd>
            <dt className="text-muted-foreground">{t('workRequests.fields.observedAt')}</dt>
            <dd>{formatDateTime(request.observedAt, i18n.resolvedLanguage)}</dd>
            <dt className="text-muted-foreground">{t('workRequests.fields.createdAt')}</dt>
            <dd>{formatDateTime(request.createdAt, i18n.resolvedLanguage)}</dd>
            {request.reviewedBy && (
              <>
                <dt className="text-muted-foreground">{t('workRequests.fields.reviewedBy')}</dt>
                <dd>
                  {request.reviewedBy.name} · {formatDateTime(request.reviewedAt, i18n.resolvedLanguage)}
                </dd>
              </>
            )}
          </dl>
          <p className="whitespace-pre-wrap rounded-md bg-muted p-3 text-sm">{request.description}</p>
          {request.rejectionReason && (
            <p className="text-sm">
              <span className="font-medium">{t('workRequests.fields.rejectionReason')} : </span>
              {request.rejectionReason}
            </p>
          )}
          {request.workOrder && (
            <p className="text-sm">
              {t('workRequests.convertedTo')}{' '}
              <Link to={`/work-orders/${request.workOrder.id}`} className="font-medium underline" dir="ltr">
                {request.workOrder.number}
              </Link>
            </p>
          )}
          {(photos.data?.length ?? 0) > 0 && (
            <div className="grid grid-cols-3 gap-2 sm:grid-cols-5">
              {photos.data!.map((photo, index) => (
                <AttachmentThumb
                  key={photo.id}
                  attachment={photo}
                  label={t('workRequests.photo', { index: index + 1 })}
                  loadUrl={() => workRequestsApi.photoUrl(request.id, photo.id)}
                />
              ))}
            </div>
          )}

          {mode === 'reject' && (
            <FormField
              id="rejectReason"
              label={t('workRequests.rejectReason')}
              hint={t('workRequests.rejectReasonHint')}
              error={submitted && !reason.trim() ? 'validation.required' : undefined}
              required
            >
              <Textarea value={reason} maxLength={2000} onChange={(e) => setReason(e.target.value)} />
            </FormField>
          )}

          {mode === 'convert' && (
            <div className="grid gap-4 rounded-md border p-4 sm:grid-cols-2">
              <FormField id="woType" label={t('workOrders.fields.type')} required>
                <NativeSelect value={type} onChange={(e) => setType(e.target.value as WorkOrderType)}>
                  {MANUAL_WORK_ORDER_TYPES.map((value) => (
                    <option key={value} value={value}>
                      {t(`workOrders.type.${value}`)}
                    </option>
                  ))}
                </NativeSelect>
              </FormField>
              <FormField id="woPriority" label={t('workOrders.fields.priority')} hint={t('workRequests.priorityHint')}>
                <NativeSelect value={priority} onChange={(e) => setPriority(e.target.value as Priority | '')}>
                  <option value="">{t(`priority.${request.urgency}`)}</option>
                  {PRIORITIES.filter((p) => p !== request.urgency).map((value) => (
                    <option key={value} value={value}>
                      {t(`priority.${value}`)}
                    </option>
                  ))}
                </NativeSelect>
              </FormField>
              <FormField id="woPlannedStart" label={t('workOrders.fields.plannedStart')}>
                <Input type="datetime-local" value={plannedStart} onChange={(e) => setPlannedStart(e.target.value)} />
              </FormField>
              <FormField
                id="woEstimated"
                label={t('workOrders.fields.estimatedMinutes')}
                error={minutesInvalid ? 'validation.number' : undefined}
              >
                <Input type="number" min={1} inputMode="numeric" value={estimatedMinutes}
                  onChange={(e) => setEstimatedMinutes(e.target.value)} />
              </FormField>
              <fieldset className="flex flex-col gap-2 sm:col-span-2">
                <legend className="mb-2 text-sm font-medium">{t('workOrders.fields.technicians')}</legend>
                <TechnicianPicker
                  technicians={technicians.data ?? []}
                  selected={technicianIds}
                  onChange={setTechnicianIds}
                  lead={lead}
                  onLeadChange={setLead}
                />
                <p className="text-xs text-muted-foreground">{t('workRequests.convertHint')}</p>
              </fieldset>
            </div>
          )}

          {formError && (
            <p role="alert" className="rounded-md bg-destructive/10 p-3 text-sm text-destructive">
              {formError}
            </p>
          )}
        </div>
      )}

      <DialogFooter className="flex-wrap gap-2">
        {mode !== 'view' ? (
          <>
            <Button variant="outline" onClick={() => { setMode('view'); setFormError(null) }}>
              {t('common.cancel')}
            </Button>
            {mode === 'reject' && request && (
              <Button
                className="bg-destructive text-white hover:bg-destructive/90"
                disabled={pending}
                onClick={() => {
                  setSubmitted(true)
                  if (reason.trim()) reject.mutate(request)
                }}
              >
                {pending && <Loader2 className="size-4 animate-spin" aria-hidden />}
                {t('workRequests.confirmReject')}
              </Button>
            )}
            {mode === 'convert' && request && (
              <Button variant="accent" disabled={pending || minutesInvalid} onClick={() => convert.mutate(request)}>
                {pending && <Loader2 className="size-4 animate-spin" aria-hidden />}
                {t('workRequests.confirmConvert')}
              </Button>
            )}
          </>
        ) : (
          <>
            <Button variant="outline" onClick={onClose}>
              {t('common.close')}
            </Button>
            {reviewable && canValidate && (
              <Button variant="outline" disabled={pending} onClick={() => { setMode('reject'); setFormError(null) }}>
                <X className="size-4" aria-hidden />
                {t('workRequests.reject')}
              </Button>
            )}
            {request?.status === 'NEW' && canValidate && (
              <Button variant="outline" disabled={pending} onClick={() => accept.mutate(request)}>
                <Check className="size-4" aria-hidden />
                {t('workRequests.accept')}
              </Button>
            )}
            {reviewable && canConvert && (
              <Button variant="accent" disabled={pending} onClick={() => { setMode('convert'); setFormError(null) }}>
                <ClipboardPlus className="size-4" aria-hidden />
                {t('workRequests.convert')}
              </Button>
            )}
          </>
        )}
      </DialogFooter>
    </DialogContent>
  )
}
