import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Camera, CheckSquare, Loader2, Pencil, Ruler, Trash2, Zap } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { DataTable, type DataTableColumn } from '@/components/DataTable'
import { PageHeader } from '@/components/PageHeader'
import { PriorityBadge, WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { PlanDueBadge } from '@/components/preventive/PlanBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { preventiveApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDate, formatDateTime, formatNumber } from '@/lib/format'
import { formatMinutes } from '@/lib/interventions'
import { intervalLabel, overdueLabel, usesCalendar, usesMeter } from '@/lib/preventive'
import type { PlanWorkOrderRef, TaskType } from '@/lib/types'

const TASK_ICONS: Record<TaskType, typeof CheckSquare> = { CHECK: CheckSquare, MEASURE: Ruler, PHOTO: Camera }

/** Fiche d'un plan préventif : règle, échéance calculée, gamme, OT générés (EF-20 à EF-23). */
export function PlanDetailPage() {
  const { id } = useParams() as { id: string }
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const canWrite = hasPermission('PREVENTIVE_WRITE')
  const [confirmDelete, setConfirmDelete] = useState(false)

  const query = useQuery({ queryKey: ['preventive', 'detail', id], queryFn: () => preventiveApi.get(id) })
  const orders = useQuery({ queryKey: ['preventive', 'detail', id, 'work-orders'], queryFn: () => preventiveApi.workOrders(id) })

  const generate = useMutation({
    mutationFn: () => preventiveApi.generate(id),
    onSuccess: (result) => {
      toast.success(
        t(result.created ? 'preventive.generated' : 'preventive.alreadyOpen', { number: result.workOrder.number }),
      )
      void queryClient.invalidateQueries({ queryKey: ['preventive'] })
      void queryClient.invalidateQueries({ queryKey: ['work-orders'] })
    },
    onError: (error) => toast.error(errorMessage(error, t)),
  })
  const remove = useMutation({
    mutationFn: () => preventiveApi.remove(id),
    onSuccess: () => {
      toast.success(t('preventive.deleted'))
      void queryClient.invalidateQueries({ queryKey: ['preventive'] })
      navigate('/preventive')
    },
    onError: (error) => {
      setConfirmDelete(false)
      toast.error(errorMessage(error, t))
    },
  })

  if (query.isPending) {
    return (
      <div className="flex items-center gap-2 p-8 text-muted-foreground" role="status">
        <Loader2 className="size-5 animate-spin" aria-hidden />
        {t('common.loading')}
      </div>
    )
  }
  if (query.isError) return <p role="alert" className="p-8 text-destructive">{errorMessage(query.error, t)}</p>

  const detail = query.data
  const plan = detail.summary
  const s = plan.schedule
  const unit = plan.meter?.unit ?? ''
  const row = (label: string, value: React.ReactNode) => (
    <>
      <dt className="text-muted-foreground">{label}</dt>
      <dd>{value === '' || value === null || value === undefined ? '—' : value}</dd>
    </>
  )
  const meterValue = (value: number | null) =>
    value === null ? '' : <bdi dir="ltr">{formatNumber(value, lang, 1)} {unit}</bdi>

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        breadcrumbs={[{ label: t('preventive.title'), to: '/preventive' }, { label: plan.name }]}
        title={plan.name}
        titleAddon={<PlanDueBadge plan={plan} />}
        description={
          <Link to={`/equipment/${plan.equipment.id}?tab=preventive`} className="underline">
            <bdi dir="ltr">{plan.equipment.code}</bdi> — {plan.equipment.name}
          </Link>
        }
        actions={
          canWrite && (
            <>
              <Button variant="accent" disabled={!plan.active || generate.isPending} onClick={() => generate.mutate()}
                title={t('preventive.generateHint')}>
                {generate.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Zap className="size-4" aria-hidden />}
                {t('preventive.generate')}
              </Button>
              <Button variant="outline" asChild>
                <Link to={`/preventive/${plan.id}/edit`}>
                  <Pencil className="size-4" aria-hidden />
                  {t('common.edit')}
                </Link>
              </Button>
              <Button variant="outline" onClick={() => setConfirmDelete(true)}>
                <Trash2 className="size-4" aria-hidden />
                {t('common.delete')}
              </Button>
            </>
          )
        }
      />

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('preventive.sections.rule')}</CardTitle>
          </CardHeader>
          <CardContent>
            <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
              {row(t('preventive.fields.trigger'), t(`preventive.trigger.${plan.triggerType}`))}
              {row(t('preventive.fields.interval'), intervalLabel(plan, t, lang))}
              {plan.meter && row(t('preventive.fields.meter'), plan.meter.name)}
              {row(t('preventive.fields.leadTime'), t('preventive.leadTimeDays', { count: plan.leadTimeDays }))}
              {row(t('preventive.fields.priority'), <PriorityBadge priority={plan.priority} />)}
              {row(t('preventive.fields.estimatedMinutes'), formatMinutes(plan.estimatedMinutes, t))}
              {row(t('preventive.fields.defaultTechnician'), plan.defaultTechnician?.name)}
              {row(t('preventive.fields.skills'), detail.requiredSkills.join(t('common.listSeparator')))}
              {row(t('preventive.fields.startDate'), formatDate(detail.startDate, lang))}
              {plan.meter && row(t('preventive.fields.meterStartValue'), meterValue(detail.meterStartValue))}
              {row(t('preventive.fields.active'), plan.active ? t('preventive.yes') : t('preventive.no'))}
            </dl>
            {detail.description && <p className="mt-4 whitespace-pre-line text-sm">{detail.description}</p>}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('preventive.sections.schedule')}</CardTitle>
          </CardHeader>
          <CardContent>
            {s.overdue && (
              <p role="status" className="mb-3 rounded-md border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm font-medium text-destructive">
                {overdueLabel(s, unit, t, lang)}
              </p>
            )}
            <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
              {row(t('preventive.fields.nextDue'), formatDate(s.effectiveDueDate, lang))}
              {plan.triggerType === 'MIXED' && s.reason && row(t('preventive.fields.reason'), t(`preventive.reason.${s.reason}`))}
              {usesCalendar(plan.triggerType) && row(t('preventive.fields.nextDueDate'), formatDate(s.nextDueDate, lang))}
              {usesMeter(plan.triggerType) && (
                <>
                  {row(t('preventive.fields.nextDueMeter'), meterValue(s.nextDueMeterValue))}
                  {row(t('preventive.fields.currentMeter'), meterValue(plan.meter?.currentValue ?? null))}
                  {row(t('preventive.fields.projected'), formatDate(s.projectedMeterDueDate, lang))}
                  {row(t('preventive.fields.rate'), s.meterRatePerDay === null ? ''
                    : t('preventive.ratePerDay', { value: formatNumber(s.meterRatePerDay, lang, 1), unit }))}
                </>
              )}
              {row(t('preventive.fields.lastDone'), formatDate(s.lastDoneDate, lang))}
              {usesMeter(plan.triggerType) && row(t('preventive.fields.lastDoneMeter'), meterValue(s.lastDoneMeterValue))}
              {row(t('preventive.fields.lastGenerated'), formatDateTime(plan.lastGeneratedAt, lang))}
              {row(t('preventive.fields.openWorkOrder'), plan.openWorkOrder && (
                <span className="flex flex-wrap items-center gap-2">
                  <Link to={`/work-orders/${plan.openWorkOrder.id}`} className="underline" dir="ltr">{plan.openWorkOrder.number}</Link>
                  <WorkOrderStatusBadge status={plan.openWorkOrder.status} />
                </span>
              ))}
            </dl>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('preventive.sections.routine')}</CardTitle>
        </CardHeader>
        <CardContent>
          {detail.tasks.length === 0 ? (
            <p className="text-sm text-muted-foreground">{t('preventive.routine.empty')}</p>
          ) : (
            <ol className="flex flex-col gap-2">
              {detail.tasks.map((task, index) => {
                const Icon = TASK_ICONS[task.type]
                return (
                  <li key={task.id} className="flex items-start gap-3 rounded-md border px-3 py-2 text-sm">
                    <span className="w-6 text-end font-medium text-muted-foreground">{index + 1}.</span>
                    <Icon className="mt-0.5 size-4 shrink-0" aria-label={t(`preventive.taskType.${task.type}`)} />
                    <span className="flex-1">{task.label}</span>
                    {task.type === 'MEASURE' && (task.minValue !== null || task.maxValue !== null) && (
                      <bdi dir="ltr" className="whitespace-nowrap text-muted-foreground">
                        {task.minValue !== null ? formatNumber(task.minValue, lang) : '…'} –{' '}
                        {task.maxValue !== null ? formatNumber(task.maxValue, lang) : '…'} {task.unit}
                      </bdi>
                    )}
                  </li>
                )
              })}
            </ol>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('preventive.sections.history')}</CardTitle>
        </CardHeader>
        <DataTable
          caption={t('preventive.sections.history')}
          columns={([
            {
              id: 'number',
              header: t('workOrders.fields.number'),
              cell: (o) => <Link to={`/work-orders/${o.id}`} className="underline" dir="ltr">{o.number}</Link>,
            },
            { id: 'status', header: t('workOrders.fields.status'), cell: (o) => <WorkOrderStatusBadge status={o.status} /> },
            { id: 'dueAt', header: t('workOrders.fields.dueAt'), cell: (o) => formatDateTime(o.dueAt, lang) },
            { id: 'actualEnd', header: t('workOrders.fields.actualEnd'), cell: (o) => formatDateTime(o.actualEnd, lang) },
            ...(plan.meter
              ? [{ id: 'meter', header: t('preventive.fields.meterAtCompletion'), cell: (o: PlanWorkOrderRef) => meterValue(o.meterValueAtCompletion) || '—' }]
              : []),
          ] satisfies DataTableColumn<PlanWorkOrderRef>[])}
          rows={orders.data}
          getRowId={(o) => o.id}
          loading={orders.isPending}
          error={orders.isError ? errorMessage(orders.error, t) : null}
          emptyMessage={t('preventive.noWorkOrders')}
        />
      </Card>

      <ConfirmDialog
        open={confirmDelete}
        onOpenChange={setConfirmDelete}
        title={t('preventive.deleteTitle')}
        description={t('preventive.deleteConfirm', { name: plan.name })}
        confirmLabel={t('common.delete')}
        pending={remove.isPending}
        onConfirm={() => remove.mutate()}
      />
    </div>
  )
}
