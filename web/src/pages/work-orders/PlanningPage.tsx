import { useState } from 'react'
import {
  DndContext,
  DragOverlay,
  KeyboardSensor,
  PointerSensor,
  useDraggable,
  useDroppable,
  useSensor,
  useSensors,
  type DragEndEvent,
  type DragStartEvent,
} from '@dnd-kit/core'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { techniciansApi, workOrdersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDate, intlLocale, APP_TIME_ZONE } from '@/lib/format'
import { formatMinutes } from '@/lib/interventions'
import {
  addDays,
  dayKey,
  mondayOf,
  reassignedTechnicians,
  rescheduledStart,
  startOfDayInstant,
  weekDays,
} from '@/lib/planning'
import { WORK_ORDER_STATUSES, type WorkOrderSummary } from '@/lib/types'
import { cn } from '@/lib/utils'
import { WorkOrderCard } from './WorkOrderCard'

/** Une journée de 8 h : au-delà, la cellule signale une surcharge. */
const DAY_CAPACITY_MINUTES = 8 * 60
const PLANNABLE = ['NEW', 'PLANNED'] as const
/** Les OT annulés n'occupent pas le planning. */
const SHOWN = WORK_ORDER_STATUSES.filter((s) => s !== 'CANCELLED')

/** Identifiant d'une carte déplaçable : un même OT apparaît sur la ligne de chacun de ses techniciens. */
const cardId = (orderId: string, technicianId: string | null) => `${orderId}|${technicianId ?? ''}`
const cellId = (technicianId: string, day: string) => `${technicianId}|${day}`

/**
 * Planning hebdomadaire des techniciens (EF-13, EF-17) : une ligne par technicien, une colonne
 * par jour (fuseau de l'usine). Glisser un OT change sa date prévue et, d'une ligne à l'autre,
 * son technicien ; un OT « Nouveau » glissé depuis la liste des non planifiés passe « Planifié ».
 */
export function PlanningPage() {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  const [monday, setMonday] = useState(() => mondayOf(dayKey(new Date())))
  const days = weekDays(monday)
  const from = startOfDayInstant(monday)
  const to = startOfDayInstant(addDays(monday, 7))

  const technicians = useQuery({ queryKey: ['technicians'], queryFn: techniciansApi.list })
  const orders = useQuery({
    queryKey: ['work-orders', 'planning', monday],
    queryFn: () => workOrdersApi.search({
      plannedFrom: from, plannedTo: to, status: SHOWN, page: 0, size: 100, sort: 'plannedStart,asc',
    }),
  })
  const unscheduled = useQuery({
    queryKey: ['work-orders', 'unscheduled'],
    queryFn: () => workOrdersApi.search({ unscheduled: true, status: ['NEW'], page: 0, size: 50, sort: 'priority,desc' }),
  })
  const workload = useQuery({
    queryKey: ['work-orders', 'workload', monday],
    queryFn: () => workOrdersApi.workload(monday, addDays(monday, 6)),
  })

  const schedule = useMutation({
    mutationFn: ({ order, plannedStart, technicianIds }: { order: WorkOrderSummary; plannedStart: string; technicianIds?: string[] }) =>
      workOrdersApi.schedule(order.id, plannedStart, technicianIds, order.version),
    onSuccess: (detail) => {
      toast.success(t('planning.moved', { number: detail.summary.number }))
    },
    onError: (error) => toast.error(errorMessage(error, t)),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['work-orders'] }),
  })

  const sensors = useSensors(useSensor(PointerSensor, { activationConstraint: { distance: 6 } }), useSensor(KeyboardSensor))
  const all = [...(orders.data?.content ?? []), ...(unscheduled.data?.content ?? [])]
  const byId = new Map(all.map((o) => [o.id, o]))

  const [active, setActive] = useState<WorkOrderSummary | null>(null)
  const onDragStart = (event: DragStartEvent) => setActive(byId.get(String(event.active.id).split('|')[0]!) ?? null)

  const onDragEnd = (event: DragEndEvent) => {
    setActive(null)
    if (!event.over) return
    const [orderId, fromTech] = String(event.active.id).split('|')
    const [toTech, day] = String(event.over.id).split('|')
    const order = byId.get(orderId!)
    if (!order || !toTech || !day) return
    const plannedStart = rescheduledStart(order.plannedStart, day)
    const technicianIds = reassignedTechnicians(order.assignees.map((a) => a.id), fromTech || null, toTech)
    if (plannedStart === order.plannedStart && !technicianIds) return
    schedule.mutate({ order, plannedStart, technicianIds })
  }

  const load = (technicianId: string, day: string) =>
    workload.data?.technicians.find((tech) => tech.id === technicianId)?.days.find((d) => d.date === day)

  const weekdayLabel = (day: string) =>
    new Intl.DateTimeFormat(intlLocale(i18n.resolvedLanguage), { weekday: 'short', day: 'numeric', month: 'short', timeZone: 'UTC' })
      .format(new Date(`${day}T12:00:00Z`))
  const today = dayKey(new Date())
  const error = technicians.error ?? orders.error

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={t('planning.title')}
        description={t('planning.subtitle', { zone: APP_TIME_ZONE })}
        actions={
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm" aria-label={t('planning.previousWeek')} onClick={() => setMonday(addDays(monday, -7))}>
              <ChevronLeft className="size-4 rtl:rotate-180" aria-hidden />
            </Button>
            <Button variant="outline" size="sm" onClick={() => setMonday(mondayOf(today))}>{t('planning.thisWeek')}</Button>
            <Button variant="outline" size="sm" aria-label={t('planning.nextWeek')} onClick={() => setMonday(addDays(monday, 7))}>
              <ChevronRight className="size-4 rtl:rotate-180" aria-hidden />
            </Button>
            <span className="text-sm font-medium" aria-live="polite">
              {t('planning.week', { from: formatDate(monday, i18n.resolvedLanguage), to: formatDate(addDays(monday, 6), i18n.resolvedLanguage) })}
            </span>
          </div>
        }
      />
      {error && <p role="alert" className="text-destructive">{errorMessage(error, t)}</p>}
      <p className="text-sm text-muted-foreground">{t('planning.hint')}</p>

      <DndContext
        sensors={sensors}
        onDragStart={onDragStart}
        onDragEnd={onDragEnd}
        onDragCancel={() => setActive(null)}
        accessibility={{ screenReaderInstructions: { draggable: t('planning.instructions') } }}
      >
        <div className="flex flex-col gap-4 2xl:flex-row">
          {/* Sous 1536 px, « À planifier » passe au-dessus : la grille garde des jours lisibles. */}
          <Card className="2xl:w-64 2xl:shrink-0">
            <CardContent className="flex flex-col gap-2 pt-4">
              <h2 className="font-semibold">{t('planning.unscheduled')}</h2>
              {unscheduled.data?.content.length === 0 && <p className="text-sm text-muted-foreground">{t('planning.noUnscheduled')}</p>}
              <ul className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 2xl:grid-cols-1">
                {unscheduled.data?.content.map((order) => (
                  <PlanningCard key={order.id} order={order} technicianId={null} />
                ))}
              </ul>
            </CardContent>
          </Card>

          <div className="min-w-0 flex-1 overflow-x-auto rounded-lg border bg-card">
            <table className="w-full min-w-[68rem] table-fixed border-collapse text-sm">
              <caption className="sr-only">{t('planning.title')}</caption>
              <thead>
                <tr>
                  <th scope="col" className="w-40 border-b p-2 text-start">{t('planning.technician')}</th>
                  {days.map((day) => (
                    <th key={day} scope="col" className={cn('border-b border-s p-2 text-start font-medium', day === today && 'bg-accent/10')}>
                      {weekdayLabel(day)}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {technicians.data?.length === 0 && (
                  <tr><td colSpan={8} className="p-4 text-center text-muted-foreground">{t('workOrders.noTechnicians')}</td></tr>
                )}
                {technicians.data?.map((tech) => (
                  <tr key={tech.id}>
                    <th scope="row" className="border-b p-2 text-start align-top font-medium">
                      {tech.name}
                      {tech.siteCode && <span className="block text-xs font-normal text-muted-foreground">{tech.siteCode}</span>}
                    </th>
                    {days.map((day) => {
                      const cellOrders = (orders.data?.content ?? []).filter(
                        (o) => o.plannedStart && dayKey(o.plannedStart) === day && o.assignees.some((a) => a.id === tech.id),
                      )
                      return (
                        <PlanningCell key={day} id={cellId(tech.id, day)} label={`${tech.name}, ${weekdayLabel(day)}`}
                          minutes={load(tech.id, day)?.plannedMinutes ?? 0} today={day === today}>
                          {cellOrders.map((order) => (
                            <PlanningCard key={order.id} order={order} technicianId={tech.id} />
                          ))}
                        </PlanningCell>
                      )
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
        {/* Carte glissée hors de la grille défilante, pour qu'elle ne soit pas rognée. */}
        <DragOverlay dropAnimation={null}>
          {active && <WorkOrderCard order={active} compact className="cursor-grabbing shadow-lg ring-2 ring-brand-orange" />}
        </DragOverlay>
      </DndContext>
    </div>
  )
}

function PlanningCell({ id, label, minutes, today, children }: {
  id: string; label: string; minutes: number; today: boolean; children: React.ReactNode
}) {
  const { t } = useTranslation()
  const { setNodeRef, isOver } = useDroppable({ id })
  const overloaded = minutes > DAY_CAPACITY_MINUTES
  return (
    <td
      ref={setNodeRef}
      aria-label={label}
      className={cn('h-24 border-b border-s p-1 align-top', today && 'bg-accent/5', isOver && 'bg-accent/15 ring-2 ring-inset ring-brand-orange')}
    >
      {minutes > 0 && (
        <p className={cn('mb-1 text-xs', overloaded ? 'font-semibold text-destructive' : 'text-muted-foreground')}>
          {overloaded ? t('planning.overloaded', { duration: formatMinutes(minutes, t) }) : formatMinutes(minutes, t)}
        </p>
      )}
      <ul className="flex flex-col gap-1">{children}</ul>
    </td>
  )
}

function PlanningCard({ order, technicianId }: { order: WorkOrderSummary; technicianId: string | null }) {
  const { t } = useTranslation()
  const movable = (PLANNABLE as readonly string[]).includes(order.status)
  const id = cardId(order.id, technicianId)
  const { attributes, listeners, setNodeRef, isDragging } = useDraggable({ id, disabled: !movable })
  return (
    <li
      ref={setNodeRef}
      {...attributes}
      {...listeners}
      aria-roledescription={t('workOrders.kanban.card')}
      aria-label={t('workOrders.kanban.cardLabel', { number: order.number, title: order.title })}
      className={cn(
        'rounded-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
        movable ? 'cursor-grab touch-none' : 'cursor-default opacity-80',
        isDragging && 'opacity-40',
      )}
    >
      <WorkOrderCard order={order} compact />
    </li>
  )
}
