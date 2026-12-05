import { CalendarClock, Lock, OctagonX, Users } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { PriorityBadge } from '@/components/interventions/InterventionBadges'
import { formatDateTime } from '@/lib/format'
import type { WorkOrderSummary } from '@/lib/types'
import { cn } from '@/lib/utils'

/** Carte d'OT (Kanban, planning) : numéro, titre, équipement, priorité, techniciens, date prévue. */
export function WorkOrderCard({ order, compact, className }: { order: WorkOrderSummary; compact?: boolean; className?: string }) {
  const { t, i18n } = useTranslation()
  const downtimeOpen = !!order.downtimeStart && !order.downtimeEnd
  return (
    <div className={cn('flex min-w-0 flex-col gap-1 rounded-md border bg-card p-2 text-sm shadow-sm', className)}>
      {/* Le badge passe sous le numéro quand la carte est étroite (planning), sans déborder. */}
      <div className="flex flex-wrap items-center justify-between gap-x-2 gap-y-1">
        <Link
          to={`/work-orders/${order.id}`}
          className={cn('whitespace-nowrap font-semibold text-brand-navy underline-offset-2 hover:underline', compact && 'text-xs')}
          dir="ltr"
          onPointerDown={(event) => event.stopPropagation()}
        >
          {order.number}
        </Link>
        <PriorityBadge priority={order.priority} />
      </div>
      <p className={cn('font-medium', compact ? 'line-clamp-1' : 'line-clamp-2')}>{order.title}</p>
      <p className="flex min-w-0 items-center gap-1 text-xs text-muted-foreground">
        {downtimeOpen && <OctagonX className="size-3.5 text-destructive" aria-label={t('workOrders.downtimeOpen')} />}
        <span dir="ltr" className="truncate">{order.equipment.code}</span>
        {order.lotoRequired && (
          <Lock
            className={cn('size-3.5', order.lotoCompleted ? 'text-success' : 'text-brand-orange')}
            aria-label={order.lotoCompleted ? t('workOrders.lockout.done') : t('workOrders.lockout.required')}
          />
        )}
      </p>
      {!compact && order.assignees.length > 0 && (
        <p className="flex items-center gap-1 text-xs text-muted-foreground">
          <Users className="size-3.5" aria-hidden />
          {order.assignees.map((a) => a.name).join(', ')}
        </p>
      )}
      {!compact && order.plannedStart && (
        <p className="flex items-center gap-1 text-xs text-muted-foreground">
          <CalendarClock className="size-3.5" aria-hidden />
          {formatDateTime(order.plannedStart, i18n.resolvedLanguage)}
        </p>
      )}
    </div>
  )
}
