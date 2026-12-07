import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Camera, CheckSquare, Loader2, MessageSquare, Ruler, TriangleAlert } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { StatusBadge } from '@/components/StatusBadge'
import { AttachmentThumb } from '@/components/interventions/AttachmentThumb'
import { SignalRequestDialog } from '@/components/interventions/SignalRequestDialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import { workOrderTasksApi, workOrdersApi, type TaskUpdatePayload } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime, formatNumber } from '@/lib/format'
import { parseDecimal } from '@/lib/preventive'
import type { TaskType, WorkOrderDetail, WorkOrderTask } from '@/lib/types'
import { cn } from '@/lib/utils'
import type { WorkOrderRights } from '../WorkOrderDetailPage'
import { workOrderKey } from '../useWorkOrderMutation'

const ICONS: Record<TaskType, typeof CheckSquare> = { CHECK: CheckSquare, MEASURE: Ruler, PHOTO: Camera }
const EDITABLE_STATUSES = ['IN_PROGRESS', 'WAITING_PARTS']

/**
 * Gamme opératoire d'un OT préventif (EF-23) : cases à cocher, mesures comparées aux seuils
 * (valeur hors seuil en rouge, DI en un clic), photos, commentaires. Remplie pendant l'exécution ;
 * le passage à Terminé est refusé tant qu'une étape manque (TASKS_INCOMPLETE).
 */
export function RoutineTab({ detail, rights }: { detail: WorkOrderDetail; rights: WorkOrderRights }) {
  const { t } = useTranslation()
  const order = detail.summary
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const canSignal = hasPermission('WORK_REQUEST_CREATE', 'WORK_REQUEST_VALIDATE')
  const editable = rights.execute && EDITABLE_STATUSES.includes(order.status)
  const tasksKey = [...workOrderKey(order.id), 'tasks'] as const
  const query = useQuery({ queryKey: tasksKey, queryFn: () => workOrderTasksApi.list(order.id) })
  const [signalFor, setSignalFor] = useState<WorkOrderTask | null>(null)

  const replace = (task: WorkOrderTask) => {
    queryClient.setQueryData<WorkOrderTask[]>(tasksKey, (tasks) => tasks?.map((x) => (x.id === task.id ? task : x)))
    // Avancement de la gamme dans la fiche OT (et ses listes).
    void queryClient.invalidateQueries({ queryKey: workOrderKey(order.id), exact: true })
  }
  const onError = (error: unknown) => {
    toast.error(errorMessage(error, t))
    void queryClient.invalidateQueries({ queryKey: workOrderKey(order.id) })
  }

  const tasks = query.data ?? []
  const done = tasks.filter((task) => task.done).length
  const outOfRange = tasks.filter((task) => task.outOfRange).length

  return (
    <Card>
      <CardHeader className="flex-row flex-wrap items-center justify-between gap-2 space-y-0">
        <CardTitle className="text-base">{t('workOrders.routine.title')}</CardTitle>
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <span>{t('workOrders.routine.progress', { done, total: tasks.length })}</span>
          {outOfRange > 0 && (
            <StatusBadge tone="danger">{t('workOrders.routine.outOfRangeCount', { count: outOfRange })}</StatusBadge>
          )}
        </div>
      </CardHeader>
      <CardContent className="flex flex-col gap-3">
        {tasks.length > 0 && (
          <div
            role="progressbar"
            aria-label={t('workOrders.routine.title')}
            aria-valuemin={0}
            aria-valuemax={tasks.length}
            aria-valuenow={done}
            className="h-2 overflow-hidden rounded-full bg-muted"
          >
            <div className="h-full bg-success transition-all" style={{ width: `${(done / tasks.length) * 100}%` }} />
          </div>
        )}
        {!editable && (
          <p className="text-sm text-muted-foreground">
            {rights.execute ? t('workOrders.routine.notEditable') : t('workOrders.routine.readOnly')}
          </p>
        )}
        {query.isPending && <p className="text-muted-foreground">{t('common.loading')}</p>}
        {query.isError && <p role="alert" className="text-destructive">{errorMessage(query.error, t)}</p>}
        <ol className="flex flex-col gap-2">
          {tasks.map((task, index) => (
            <TaskRow
              key={task.id}
              task={task}
              rank={index + 1}
              workOrderId={order.id}
              editable={editable}
              canSignal={canSignal}
              onSaved={replace}
              onError={onError}
              onSignal={() => setSignalFor(task)}
            />
          ))}
        </ol>
      </CardContent>
      {signalFor && (
        <SignalRequestDialog
          title={t('workOrders.routine.signalTitle', { label: signalFor.label })}
          hint={t('workOrders.routine.signalHint')}
          onClose={() => setSignalFor(null)}
          submit={(values) => workOrderTasksApi.workRequest(order.id, signalFor.id, values)}
          onCreated={(request) => {
            toast.success(t('workOrders.routine.signalCreated', { number: request.number }))
            setSignalFor(null)
            void queryClient.invalidateQueries({ queryKey: tasksKey })
            void queryClient.invalidateQueries({ queryKey: ['work-requests'] })
          }}
        />
      )}
    </Card>
  )
}

interface TaskRowProps {
  task: WorkOrderTask
  /** Rang affiché (les positions de l'API commencent à 0). */
  rank: number
  workOrderId: string
  editable: boolean
  canSignal: boolean
  onSaved: (task: WorkOrderTask) => void
  onError: (error: unknown) => void
  onSignal: () => void
}

function TaskRow({ task, rank, workOrderId, editable, canSignal, onSaved, onError, onSignal }: TaskRowProps) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const Icon = ICONS[task.type]
  const [measure, setMeasure] = useState(task.measuredValue === null ? '' : String(task.measuredValue))
  const [commentOpen, setCommentOpen] = useState(false)
  const [comment, setComment] = useState(task.comment ?? '')

  // Le commentaire est réécrit à chaque envoi : on renvoie toujours la valeur actuelle.
  const update = useMutation({
    mutationFn: (patch: Partial<TaskUpdatePayload>) =>
      workOrderTasksApi.update(workOrderId, task.id, {
        comment: task.comment,
        ...(task.type === 'MEASURE' ? { measuredValue: task.measuredValue } : {}),
        ...patch,
        version: task.version,
      }),
    onSuccess: (saved) => {
      onSaved(saved)
      setCommentOpen(false)
    },
    onError,
  })
  const photo = useMutation({
    mutationFn: (file: File) => workOrderTasksApi.photo(workOrderId, task.id, file),
    onSuccess: onSaved,
    onError,
  })

  const parsed = parseDecimal(measure)
  const measureInvalid = Number.isNaN(parsed)
  const range =
    task.type === 'MEASURE' && (task.minValue !== null || task.maxValue !== null)
      ? `${task.minValue !== null ? formatNumber(task.minValue, lang) : '…'} – ${task.maxValue !== null ? formatNumber(task.maxValue, lang) : '…'} ${task.unit ?? ''}`
      : null
  const busy = update.isPending || photo.isPending

  return (
    <li className={cn('flex flex-col gap-2 rounded-md border p-3', task.outOfRange && 'border-destructive/50 bg-destructive/5')}>
      <div className="flex flex-wrap items-start gap-3">
        <span className="w-6 text-end text-sm font-medium text-muted-foreground">{rank}.</span>
        {task.type === 'CHECK' ? (
          <input
            type="checkbox"
            id={`task-${task.id}`}
            className="mt-0.5 size-5 accent-[var(--color-success)]"
            checked={task.done}
            disabled={!editable || busy}
            onChange={(event) => update.mutate({ checked: event.target.checked })}
          />
        ) : (
          <Icon className="mt-0.5 size-5 shrink-0 text-muted-foreground" aria-hidden />
        )}
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <label htmlFor={task.type === 'CHECK' ? `task-${task.id}` : `measure-${task.id}`} className="text-sm font-medium">
            {task.label}
          </label>
          <span className="text-xs text-muted-foreground">
            {t(`preventive.taskType.${task.type}`)}
            {range && <> · {t('workOrders.routine.expected')} <bdi dir="ltr">{range}</bdi></>}
            {task.doneBy && task.doneAt && (
              <> · {t('workOrders.routine.doneBy', { name: task.doneBy.name, date: formatDateTime(task.doneAt, lang) })}</>
            )}
          </span>
        </div>
        {task.done && <StatusBadge tone="success">{t('workOrders.routine.done')}</StatusBadge>}
      </div>

      {task.type === 'MEASURE' && (
        <div className="flex flex-wrap items-center gap-2 ps-9">
          <form
            className="flex items-center gap-2"
            noValidate
            onSubmit={(event) => {
              event.preventDefault()
              if (parsed !== null && !measureInvalid) update.mutate({ measuredValue: parsed })
            }}
          >
            <Input
              id={`measure-${task.id}`}
              className={cn('w-32', task.outOfRange && 'border-destructive font-semibold text-destructive')}
              inputMode="decimal"
              dir="ltr"
              value={measure}
              disabled={!editable || busy}
              aria-invalid={measureInvalid || task.outOfRange || undefined}
              onChange={(event) => setMeasure(event.target.value)}
            />
            <span className="text-sm text-muted-foreground" dir="ltr">{task.unit}</span>
            {editable && (
              <Button type="submit" size="sm" variant="outline" disabled={busy || parsed === null || measureInvalid}>
                {update.isPending && <Loader2 className="size-4 animate-spin" aria-hidden />}
                {t('common.save')}
              </Button>
            )}
          </form>
          {measureInvalid && <span className="text-xs text-destructive">{t('validation.number')}</span>}
          {task.outOfRange && (
            <span className="flex items-center gap-1 text-sm font-medium text-destructive" role="status">
              <TriangleAlert className="size-4" aria-hidden />
              {t('workOrders.routine.outOfRange')}
            </span>
          )}
        </div>
      )}

      {task.type === 'PHOTO' && (
        <div className="flex flex-wrap items-end gap-3 ps-9">
          {task.photo && (
            <div className="w-28">
              <AttachmentThumb attachment={task.photo} label={task.label}
                loadUrl={() => workOrdersApi.attachmentUrl(workOrderId, task.photo!.id)} />
            </div>
          )}
          {editable && (
            <label className="inline-flex h-9 w-fit cursor-pointer items-center gap-2 rounded-md border bg-card px-3 text-sm font-medium hover:bg-muted focus-within:ring-2 focus-within:ring-ring">
              {photo.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Camera className="size-4" aria-hidden />}
              {task.photo ? t('workOrders.routine.replacePhoto') : t('workOrders.routine.addPhoto')}
              <input type="file" accept="image/jpeg,image/png,image/webp" capture="environment" className="sr-only"
                onChange={(event) => {
                  const file = event.target.files?.[0]
                  if (file) photo.mutate(file)
                  event.target.value = ''
                }} />
            </label>
          )}
        </div>
      )}

      <div className="flex flex-wrap items-center gap-2 ps-9">
        {task.comment && !commentOpen && <p className="text-sm italic text-muted-foreground">« {task.comment} »</p>}
        {editable && !commentOpen && (
          <Button size="sm" variant="ghost" onClick={() => setCommentOpen(true)}>
            <MessageSquare className="size-4" aria-hidden />
            {task.comment ? t('workOrders.routine.editComment') : t('workOrders.routine.addComment')}
          </Button>
        )}
        {task.workRequest ? (
          <Link to={`/work-requests?open=${task.workRequest.id}`} className="text-sm underline">
            {t('workOrders.routine.requestLink')} <bdi dir="ltr">{task.workRequest.number}</bdi>
          </Link>
        ) : (
          canSignal && (task.outOfRange || editable) && (
            <Button size="sm" variant={task.outOfRange ? 'accent' : 'ghost'} onClick={onSignal}>
              <TriangleAlert className="size-4" aria-hidden />
              {t('workOrders.routine.signal')}
            </Button>
          )
        )}
      </div>
      {commentOpen && (
        <form
          className="flex flex-col gap-2 ps-9"
          onSubmit={(event) => {
            event.preventDefault()
            update.mutate({ comment: comment.trim() || null })
          }}
        >
          <Textarea rows={2} maxLength={2000} aria-label={t('workOrders.routine.comment', { label: task.label })}
            value={comment} autoFocus onChange={(event) => setComment(event.target.value)} />
          <div className="flex gap-2">
            <Button type="submit" size="sm" disabled={busy}>{t('common.save')}</Button>
            <Button type="button" size="sm" variant="outline" onClick={() => {
              setComment(task.comment ?? '')
              setCommentOpen(false)
            }}>
              {t('common.cancel')}
            </Button>
          </div>
        </form>
      )}
    </li>
  )
}
