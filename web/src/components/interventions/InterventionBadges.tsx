import { useTranslation } from 'react-i18next'
import { StatusBadge } from '@/components/StatusBadge'
import { PRIORITY_TONES, WORK_ORDER_STATUS_TONES, WORK_REQUEST_STATUS_TONES } from '@/lib/interventions'
import type { Priority, WorkOrderStatus, WorkRequestStatus } from '@/lib/types'

export function PriorityBadge({ priority }: { priority: Priority }) {
  const { t } = useTranslation()
  return <StatusBadge tone={PRIORITY_TONES[priority]}>{t(`priority.${priority}`)}</StatusBadge>
}

export function WorkRequestStatusBadge({ status }: { status: WorkRequestStatus }) {
  const { t } = useTranslation()
  return <StatusBadge tone={WORK_REQUEST_STATUS_TONES[status]}>{t(`workRequests.status.${status}`)}</StatusBadge>
}

export function WorkOrderStatusBadge({ status }: { status: WorkOrderStatus }) {
  const { t } = useTranslation()
  return <StatusBadge tone={WORK_ORDER_STATUS_TONES[status]}>{t(`workOrders.status.${status}`)}</StatusBadge>
}
