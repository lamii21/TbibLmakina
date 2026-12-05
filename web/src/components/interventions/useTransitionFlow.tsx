import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import { workOrdersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { ApiError } from '@/lib/http'
import { transitionNeeds } from '@/lib/interventions'
import type { WorkOrderDetail, WorkOrderStatus, WorkOrderSummary } from '@/lib/types'
import { TransitionDialog, type PendingTransition } from './TransitionDialog'

/**
 * Enchaînement d'un changement de statut (Kanban, fiche OT) : envoi direct quand la transition
 * n'exige rien, sinon dialogue de saisie. Une consignation manquante renvoie vers l'onglet
 * « Consignation » de l'OT.
 */
export function useTransitionFlow(onDone?: (detail: WorkOrderDetail) => void) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [pending, setPending] = useState<PendingTransition | null>(null)

  const lockoutRequired = (order: WorkOrderSummary) => {
    setPending(null)
    toast.error(t('errors.LOCKOUT_REQUIRED'), {
      action: { label: t('workOrders.lockout.open'), onClick: () => navigate(`/work-orders/${order.id}?tab=lockout`) },
    })
  }

  const done = (detail: WorkOrderDetail) => {
    setPending(null)
    toast.success(t('workOrders.transition.done', {
      number: detail.summary.number,
      status: t(`workOrders.status.${detail.summary.status}`),
    }))
    queryClient.setQueryData(['work-orders', 'detail', detail.summary.id], detail)
    void queryClient.invalidateQueries({ queryKey: ['work-orders'] })
    void queryClient.invalidateQueries({ queryKey: ['equipment'] })
    onDone?.(detail)
  }

  const direct = useMutation({
    mutationFn: ({ order, to }: PendingTransition) => workOrdersApi.transition(order.id, { to, version: order.version }),
    onSuccess: done,
    onError: (error, { order }) => {
      if (error instanceof ApiError && error.code === 'LOCKOUT_REQUIRED') {
        lockoutRequired(order)
        return
      }
      toast.error(errorMessage(error, t))
      void queryClient.invalidateQueries({ queryKey: ['work-orders'] })
    },
  })

  const request = (order: WorkOrderSummary, to: WorkOrderStatus) => {
    if (transitionNeeds(order, to).direct) direct.mutate({ order, to })
    else setPending({ order, to })
  }

  const dialog = (
    <TransitionDialog pending={pending} onClose={() => setPending(null)} onDone={done} onLockoutRequired={lockoutRequired} />
  )

  return { request, dialog, busy: direct.isPending }
}
