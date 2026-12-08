import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Pencil } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { EquipmentStatusBadge, CriticalityBadge } from '@/components/equipment/EquipmentStatusBadge'
import { PriorityBadge } from '@/components/interventions/InterventionBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { techniciansApi, workOrdersApi } from '@/lib/endpoints'
import { formatDateTime, formatMoney, formatNumber, fromDateTimeLocalValue, toDateTimeLocalValue } from '@/lib/format'
import { formatMinutes } from '@/lib/interventions'
import type { WorkOrderDetail } from '@/lib/types'
import { TechnicianPicker } from '../../work-requests/TechnicianPicker'
import type { WorkOrderRights } from '../WorkOrderDetailPage'
import { useWorkOrderMutation } from '../useWorkOrderMutation'

const EDITABLE = (status: string) => status !== 'CLOSED' && status !== 'CANCELLED'
const local = (value: string | null) => (value ? toDateTimeLocalValue(new Date(value)) : '')

export function SummaryTab({ detail, rights }: { detail: WorkOrderDetail; rights: WorkOrderRights }) {
  const { t, i18n } = useTranslation()
  const order = detail.summary
  const lang = i18n.resolvedLanguage
  const [editAssignees, setEditAssignees] = useState(false)
  const [technicianIds, setTechnicianIds] = useState<string[]>([])
  const [lead, setLead] = useState<string | null>(null)
  const [editDowntime, setEditDowntime] = useState(false)
  const [downStart, setDownStart] = useState('')
  const [downEnd, setDownEnd] = useState('')
  const technicians = useQuery({ queryKey: ['technicians'], queryFn: techniciansApi.list, enabled: editAssignees })

  const assign = useWorkOrderMutation(order.id,
    () => workOrdersApi.assign(order.id, technicianIds, lead, order.version), 'workOrders.assigned')
  const downtime = useWorkOrderMutation(order.id,
    () => workOrdersApi.downtime(order.id, downStart ? fromDateTimeLocalValue(downStart) : null,
      downEnd ? fromDateTimeLocalValue(downEnd) : null, order.version), 'workOrders.downtimeSaved')

  const row = (label: string, value: React.ReactNode) => (
    <>
      <dt className="text-muted-foreground">{label}</dt>
      <dd>{value || '—'}</dd>
    </>
  )

  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <Card>
        <CardContent className="pt-6">
          <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
            {row(t('workOrders.fields.equipment'), (
              <span className="flex flex-wrap items-center gap-2">
                <Link to={`/equipment/${order.equipment.id}`} className="font-medium underline">
                  <span dir="ltr">{order.equipment.code}</span> — {order.equipment.name}
                </Link>
                <EquipmentStatusBadge status={order.equipment.status} />
                <CriticalityBadge criticality={order.equipment.criticality} />
              </span>
            ))}
            {row(t('equipment.fields.area'), order.equipment.areaName)}
            {row(t('workOrders.fields.type'), t(`workOrders.type.${order.type}`))}
            {detail.preventivePlan && row(t('workOrders.fields.preventivePlan'), (
              <Link to={`/preventive/${detail.preventivePlan.id}`} className="underline">{detail.preventivePlan.name}</Link>
            ))}
            {row(t('workOrders.fields.priority'), <PriorityBadge priority={order.priority} />)}
            {row(t('workOrders.fields.plannedStart'), formatDateTime(order.plannedStart, lang))}
            {row(t('workOrders.fields.dueAt'), formatDateTime(order.dueAt, lang))}
            {row(t('workOrders.fields.estimatedMinutes'), formatMinutes(order.estimatedMinutes, t))}
            {row(t('workOrders.fields.actualStart'), formatDateTime(detail.actualStart, lang))}
            {row(t('workOrders.fields.actualEnd'), formatDateTime(detail.actualEnd, lang))}
            {row(t('workOrders.fields.workRequest'), detail.workRequestNumber && order.workRequestId && (
              <Link to={`/work-requests?open=${order.workRequestId}`} className="underline" dir="ltr">
                {detail.workRequestNumber}
              </Link>
            ))}
            {row(t('workOrders.fields.createdBy'), detail.createdBy?.name
              ?? (detail.preventivePlan ? t('workOrders.generatedBySystem') : null))}
            {detail.meterValueAtCompletion !== null && row(t('workOrders.fields.meterValueAtCompletion'),
              <bdi dir="ltr">{formatNumber(detail.meterValueAtCompletion, lang)}</bdi>)}
            {detail.closedAt && row(t('workOrders.fields.closedBy'),
              `${detail.closedBy?.name ?? ''} · ${formatDateTime(detail.closedAt, lang)}`)}
            {detail.externalCost !== null && row(t('workOrders.fields.externalCost'), String(detail.externalCost))}
            {detail.partsCost != null && row(t('workOrders.fields.partsCost'), formatMoney(detail.partsCost, lang))}
          </dl>
          {detail.description && <p className="mt-4 whitespace-pre-wrap rounded-md bg-muted p-3 text-sm">{detail.description}</p>}
        </CardContent>
      </Card>

      <div className="flex flex-col gap-4">
        <Card>
          <CardContent className="flex flex-col gap-3 pt-6">
            <div className="flex items-center justify-between">
              <h2 className="font-semibold">{t('workOrders.fields.technicians')}</h2>
              {rights.manage && EDITABLE(order.status) && !editAssignees && (
                <Button variant="ghost" size="sm" onClick={() => {
                  setTechnicianIds(order.assignees.map((a) => a.id))
                  setLead(order.assignees.find((a) => a.lead)?.id ?? null)
                  setEditAssignees(true)
                }}>
                  <Pencil className="size-4" aria-hidden />
                  {t('common.edit')}
                </Button>
              )}
            </div>
            {editAssignees ? (
              <>
                <TechnicianPicker technicians={technicians.data ?? []} selected={technicianIds}
                  onChange={setTechnicianIds} lead={lead} onLeadChange={setLead} />
                <div className="flex gap-2">
                  <Button variant="outline" size="sm" onClick={() => setEditAssignees(false)}>{t('common.cancel')}</Button>
                  <Button size="sm" disabled={assign.isPending}
                    onClick={() => assign.mutate(undefined, { onSuccess: () => setEditAssignees(false) })}>
                    {t('common.save')}
                  </Button>
                </div>
              </>
            ) : order.assignees.length === 0 ? (
              <p className="text-sm text-muted-foreground">{t('workOrders.unassigned')}</p>
            ) : (
              <ul className="flex flex-col gap-1 text-sm">
                {order.assignees.map((a) => (
                  <li key={a.id}>
                    {a.name}
                    {a.lead && <span className="ms-2 text-xs text-muted-foreground">({t('workOrders.lead')})</span>}
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardContent className="flex flex-col gap-3 pt-6">
            <div className="flex items-center justify-between">
              <h2 className="font-semibold">{t('workOrders.downtime.title')}</h2>
              {rights.execute && EDITABLE(order.status) && !editDowntime && (
                <Button variant="ghost" size="sm" onClick={() => {
                  setDownStart(local(order.downtimeStart))
                  setDownEnd(local(order.downtimeEnd))
                  setEditDowntime(true)
                }}>
                  <Pencil className="size-4" aria-hidden />
                  {t('workOrders.downtime.correct')}
                </Button>
              )}
            </div>
            {editDowntime ? (
              <div className="grid gap-3 sm:grid-cols-2">
                <label className="flex flex-col gap-1 text-sm">
                  {t('workOrders.downtime.start')}
                  <Input type="datetime-local" value={downStart} onChange={(e) => setDownStart(e.target.value)} />
                </label>
                <label className="flex flex-col gap-1 text-sm">
                  {t('workOrders.downtime.end')}
                  <Input type="datetime-local" value={downEnd} disabled={order.status !== 'DONE'}
                    onChange={(e) => setDownEnd(e.target.value)} />
                </label>
                <p className="text-xs text-muted-foreground sm:col-span-2">{t('workOrders.downtime.correctHint')}</p>
                <div className="flex gap-2 sm:col-span-2">
                  <Button variant="outline" size="sm" onClick={() => setEditDowntime(false)}>{t('common.cancel')}</Button>
                  <Button size="sm" disabled={downtime.isPending}
                    onClick={() => downtime.mutate(undefined, { onSuccess: () => setEditDowntime(false) })}>
                    {t('common.save')}
                  </Button>
                </div>
              </div>
            ) : !order.downtimeStart ? (
              <p className="text-sm text-muted-foreground">{t('workOrders.downtime.none')}</p>
            ) : (
              <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
                {row(t('workOrders.downtime.start'), formatDateTime(order.downtimeStart, lang))}
                {row(t('workOrders.downtime.end'), order.downtimeEnd
                  ? formatDateTime(order.downtimeEnd, lang)
                  : <span className="font-medium text-destructive">{t('workOrders.downtime.ongoing')}</span>)}
                {detail.downtimeMinutes !== null && row(t('workOrders.downtime.duration'), formatMinutes(detail.downtimeMinutes, t))}
              </dl>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
