import { useQuery } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useParams, useSearchParams } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { PageHeader } from '@/components/PageHeader'
import { WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { useTransitionFlow } from '@/components/interventions/useTransitionFlow'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { workOrdersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { WORK_ORDER_STATUSES, type WorkOrderDetail, type WorkOrderStatus } from '@/lib/types'
import { SyncConflictsBanner } from '@/pages/sync-conflicts/SyncConflictsBanner'
import { HistoryTab } from './tabs/HistoryTab'
import { LaborTab } from './tabs/LaborTab'
import { LockoutTab } from './tabs/LockoutTab'
import { PartsTab } from './tabs/PartsTab'
import { PhotosTab } from './tabs/PhotosTab'
import { ReportTab } from './tabs/ReportTab'
import { RoutineTab } from './tabs/RoutineTab'
import { SummaryTab } from './tabs/SummaryTab'
import { workOrderKey } from './useWorkOrderMutation'

/** Droits de l'utilisateur sur un OT (miroir des contrôles de l'API, confort d'interface). */
export interface WorkOrderRights {
  /** Responsable : affectation, planification, correction pour tous. */
  manage: boolean
  /** Exécution : responsable, ou technicien affecté. */
  execute: boolean
}

const TABS = ['summary', 'routine', 'report', 'labor', 'parts', 'photos', 'lockout', 'history'] as const
type Tab = (typeof TABS)[number]

/** Ordre d'affichage des boutons de transition : dans le sens du cycle de vie. */
const orderOf = (status: WorkOrderStatus) => WORK_ORDER_STATUSES.indexOf(status)

/** Fiche OT (EF-13 à EF-16, EI-07). */
export function WorkOrderDetailPage() {
  const { id } = useParams() as { id: string }
  const { t } = useTranslation()
  const { user, hasPermission } = useAuth()
  const [params, setParams] = useSearchParams()
  const flow = useTransitionFlow()
  const query = useQuery({ queryKey: workOrderKey(id), queryFn: () => workOrdersApi.get(id) })

  const tabParam = params.get('tab') as Tab | null
  const requestedTab: Tab = tabParam && TABS.includes(tabParam) ? tabParam : 'summary'
  const setTab = (next: string) => {
    const nextParams = new URLSearchParams(params)
    nextParams.set('tab', next)
    setParams(nextParams, { replace: true })
  }

  if (query.isPending) {
    return (
      <div className="flex items-center gap-2 p-8 text-muted-foreground" role="status">
        <Loader2 className="size-5 animate-spin" aria-hidden />
        {t('common.loading')}
      </div>
    )
  }
  if (query.isError) {
    return <p role="alert" className="p-8 text-destructive">{errorMessage(query.error, t)}</p>
  }

  const detail: WorkOrderDetail = query.data
  const hasRoutine = detail.tasks.total > 0
  const canSeeParts = hasPermission('STOCK_READ')
  const tab: Tab = (requestedTab === 'routine' && !hasRoutine) || (requestedTab === 'parts' && !canSeeParts) ? 'summary' : requestedTab
  const order = detail.summary
  const assigned = !!user && order.assignees.some((a) => a.id === user.id)
  const rights: WorkOrderRights = {
    manage: hasPermission('WORK_ORDER_UPDATE_ALL'),
    execute: hasPermission('WORK_ORDER_UPDATE_ALL') || (hasPermission('WORK_ORDER_UPDATE_ASSIGNED') && assigned),
  }
  const transitions = [...order.allowedTransitions].sort((a, b) => orderOf(a) - orderOf(b))

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        breadcrumbs={[{ label: t('workOrders.title'), to: '/work-orders' }, { label: order.number }]}
        title={<span dir="ltr">{order.number}</span>}
        titleAddon={<WorkOrderStatusBadge status={order.status} />}
        description={order.title}
        actions={transitions.map((to) => (
          <Button
            key={to}
            variant={to === 'CANCELLED' ? 'outline' : 'accent'}
            disabled={flow.busy}
            onClick={() => flow.request(order, to)}
          >
            {order.status === 'DONE' && to === 'IN_PROGRESS'
              ? t('workOrders.actions.reopen')
              : t(`workOrders.actions.${to}`)}
          </Button>
        ))}
      />

      <SyncConflictsBanner workOrderId={order.id} />

      <Tabs value={tab} onValueChange={setTab}>
        <TabsList aria-label={t('workOrders.tabs.label')}>
          <TabsTrigger value="summary">{t('workOrders.tabs.summary')}</TabsTrigger>
          {hasRoutine && (
            <TabsTrigger value="routine">
              {t('workOrders.tabs.routine')}
              <span className="text-xs text-muted-foreground" dir="ltr">
                {detail.tasks.done}/{detail.tasks.total}
              </span>
              {detail.tasks.outOfRange > 0 && (
                <span className="size-2 rounded-full bg-destructive"
                  aria-label={t('workOrders.routine.outOfRangeCount', { count: detail.tasks.outOfRange })} />
              )}
            </TabsTrigger>
          )}
          <TabsTrigger value="report">{t('workOrders.tabs.report')}</TabsTrigger>
          <TabsTrigger value="labor">{t('workOrders.tabs.labor')}</TabsTrigger>
          {canSeeParts && <TabsTrigger value="parts">{t('workOrders.tabs.parts')}</TabsTrigger>}
          <TabsTrigger value="photos">{t('workOrders.tabs.photos')}</TabsTrigger>
          <TabsTrigger value="lockout">
            {t('workOrders.tabs.lockout')}
            {detail.lockout.required && !detail.lockout.completed && (
              <span className="size-2 rounded-full bg-brand-orange" aria-label={t('workOrders.lockout.required')} />
            )}
          </TabsTrigger>
          <TabsTrigger value="history">{t('workOrders.tabs.history')}</TabsTrigger>
        </TabsList>
        <TabsContent value="summary"><SummaryTab detail={detail} rights={rights} /></TabsContent>
        {hasRoutine && <TabsContent value="routine"><RoutineTab detail={detail} rights={rights} /></TabsContent>}
        <TabsContent value="report"><ReportTab key={order.id} detail={detail} rights={rights} /></TabsContent>
        <TabsContent value="labor"><LaborTab detail={detail} rights={rights} /></TabsContent>
        {canSeeParts && <TabsContent value="parts"><PartsTab detail={detail} /></TabsContent>}
        <TabsContent value="photos"><PhotosTab detail={detail} rights={rights} /></TabsContent>
        <TabsContent value="lockout"><LockoutTab detail={detail} rights={rights} /></TabsContent>
        <TabsContent value="history"><HistoryTab detail={detail} /></TabsContent>
      </Tabs>
      {flow.dialog}
    </div>
  )
}
