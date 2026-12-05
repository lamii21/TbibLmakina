import { useState } from 'react'
import {
  DndContext,
  KeyboardSensor,
  PointerSensor,
  useDraggable,
  useDroppable,
  useSensor,
  useSensors,
  type Announcements,
  type DragEndEvent,
  type DragStartEvent,
} from '@dnd-kit/core'
import { useTranslation } from 'react-i18next'
import { kanbanColumnState, type KanbanColumnState } from '@/lib/interventions'
import type { WorkOrderStatus, WorkOrderSummary } from '@/lib/types'
import { cn } from '@/lib/utils'
import { WorkOrderCard } from './WorkOrderCard'

interface KanbanProps {
  columns: readonly WorkOrderStatus[]
  orders: WorkOrderSummary[]
  /** Dépôt d'une carte sur une colonne autorisée. */
  onMove: (order: WorkOrderSummary, to: WorkOrderStatus) => void
}

/**
 * Kanban des OT. Pendant le glisser, seules les colonnes de `allowedTransitions` (calculées par
 * l'API pour l'utilisateur courant, ADR 0009) acceptent la carte ; les autres sont grisées.
 * Clavier : Espace pour saisir, flèches pour déplacer, Espace pour déposer, Échap pour annuler.
 */
export function WorkOrderKanban({ columns, orders, onMove }: KanbanProps) {
  const { t } = useTranslation()
  const [active, setActive] = useState<WorkOrderSummary | null>(null)
  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 6 } }),
    useSensor(KeyboardSensor),
  )
  const byId = new Map(orders.map((o) => [o.id, o]))
  const columnName = (id: unknown) => t(`workOrders.status.${String(id)}`)

  const announcements: Announcements = {
    onDragStart: ({ active: a }) => t('workOrders.kanban.pickedUp', { number: byId.get(String(a.id))?.number }),
    onDragOver: ({ active: a, over }) =>
      over
        ? t('workOrders.kanban.over', { number: byId.get(String(a.id))?.number, column: columnName(over.id) })
        : t('workOrders.kanban.notOver'),
    onDragEnd: ({ active: a, over }) =>
      over
        ? t('workOrders.kanban.dropped', { number: byId.get(String(a.id))?.number, column: columnName(over.id) })
        : t('workOrders.kanban.cancelled'),
    onDragCancel: () => t('workOrders.kanban.cancelled'),
  }

  const onDragStart = (event: DragStartEvent) => setActive(byId.get(String(event.active.id)) ?? null)
  const onDragEnd = (event: DragEndEvent) => {
    const order = byId.get(String(event.active.id))
    setActive(null)
    const to = event.over?.id as WorkOrderStatus | undefined
    if (order && to && kanbanColumnState(order, to) === 'allowed') onMove(order, to)
  }

  return (
    <DndContext
      sensors={sensors}
      onDragStart={onDragStart}
      onDragEnd={onDragEnd}
      onDragCancel={() => setActive(null)}
      accessibility={{ announcements, screenReaderInstructions: { draggable: t('workOrders.kanban.instructions') } }}
    >
      <div className="flex gap-3 overflow-x-auto pb-2" role="list" aria-label={t('workOrders.kanban.label')}>
        {columns.map((status) => (
          <KanbanColumn
            key={status}
            status={status}
            state={active ? kanbanColumnState(active, status) : null}
            orders={orders.filter((o) => o.status === status)}
          />
        ))}
      </div>
    </DndContext>
  )
}

function KanbanColumn({ status, state, orders }: { status: WorkOrderStatus; state: KanbanColumnState | null; orders: WorkOrderSummary[] }) {
  const { t } = useTranslation()
  const forbidden = state === 'forbidden'
  const { setNodeRef, isOver } = useDroppable({ id: status, disabled: forbidden || state === 'current' })
  return (
    <section
      ref={setNodeRef}
      role="listitem"
      aria-label={t('workOrders.kanban.column', { column: t(`workOrders.status.${status}`), count: orders.length })}
      aria-disabled={forbidden || undefined}
      data-state={state ?? 'idle'}
      className={cn(
        'flex w-64 shrink-0 flex-col gap-2 rounded-lg border bg-muted/50 p-2 transition-opacity',
        forbidden && 'opacity-40 grayscale',
        state === 'allowed' && 'border-2 border-dashed border-brand-orange',
        isOver && state === 'allowed' && 'bg-accent/10',
      )}
    >
      <h2 className="flex items-center justify-between px-1 text-sm font-semibold">
        {t(`workOrders.status.${status}`)}
        <span className="rounded-full bg-card px-2 text-xs text-muted-foreground">{orders.length}</span>
      </h2>
      {forbidden && <p className="px-1 text-xs text-muted-foreground">{t('workOrders.kanban.forbidden')}</p>}
      <ul className="flex min-h-24 flex-col gap-2">
        {orders.map((order) => (
          <DraggableCard key={order.id} order={order} />
        ))}
      </ul>
    </section>
  )
}

function DraggableCard({ order }: { order: WorkOrderSummary }) {
  const { t } = useTranslation()
  const movable = order.allowedTransitions.length > 0
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({ id: order.id, disabled: !movable })
  const style = transform ? { transform: `translate3d(${transform.x}px, ${transform.y}px, 0)` } : undefined
  return (
    <li
      ref={setNodeRef}
      style={style}
      {...attributes}
      {...listeners}
      aria-roledescription={t('workOrders.kanban.card')}
      aria-label={t('workOrders.kanban.cardLabel', { number: order.number, title: order.title })}
      className={cn(
        'rounded-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
        movable ? 'cursor-grab touch-none' : 'cursor-default',
        isDragging && 'relative z-10 shadow-lg ring-2 ring-brand-orange',
      )}
    >
      <WorkOrderCard order={order} />
    </li>
  )
}
