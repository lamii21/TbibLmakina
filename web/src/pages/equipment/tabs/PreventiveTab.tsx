import { useQuery } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { DataTable } from '@/components/DataTable'
import { WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { PlanDueBadge, PlanDueText } from '@/components/preventive/PlanBadges'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { preventiveApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDate } from '@/lib/format'
import { intervalLabel } from '@/lib/preventive'

/** Onglet Préventif de la fiche équipement (« carnet de vaccination ») : plans et échéances. */
export function PreventiveTab({ equipmentId }: { equipmentId: string }) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const { hasPermission } = useAuth()
  const query = useQuery({
    queryKey: ['preventive', 'equipment', equipmentId],
    queryFn: () => preventiveApi.forEquipment(equipmentId),
  })

  return (
    <div className="flex flex-col gap-4">
      {hasPermission('PREVENTIVE_WRITE') && (
        <div className="flex justify-end">
          <Button variant="outline" asChild>
            <Link to={`/preventive/new?equipmentId=${equipmentId}`}>
              <Plus className="size-4" aria-hidden />
              {t('preventive.create')}
            </Link>
          </Button>
        </div>
      )}
      <Card>
        <DataTable
          caption={t('equipment.tabs.preventive')}
          columns={[
            {
              id: 'name',
              header: t('preventive.fields.name'),
              cell: (p) => <Link to={`/preventive/${p.id}`} className="font-medium underline">{p.name}</Link>,
            },
            { id: 'interval', header: t('preventive.fields.interval'), cell: (p) => intervalLabel(p, t, lang) },
            { id: 'lastDone', header: t('preventive.fields.lastDone'), cell: (p) => formatDate(p.schedule.lastDoneDate, lang) || '—' },
            { id: 'nextDue', header: t('preventive.fields.nextDue'), cell: (p) => <PlanDueText plan={p} /> },
            { id: 'state', header: t('preventive.fields.state'), cell: (p) => <PlanDueBadge plan={p} /> },
            {
              id: 'openWorkOrder',
              header: t('preventive.fields.openWorkOrder'),
              cell: (p) => p.openWorkOrder ? (
                <span className="flex flex-wrap items-center gap-2">
                  <Link to={`/work-orders/${p.openWorkOrder.id}`} className="underline" dir="ltr">{p.openWorkOrder.number}</Link>
                  <WorkOrderStatusBadge status={p.openWorkOrder.status} />
                </span>
              ) : '—',
            },
          ]}
          rows={query.data}
          getRowId={(p) => p.id}
          loading={query.isPending}
          error={query.isError ? errorMessage(query.error, t) : null}
          emptyMessage={t('preventive.emptyEquipment')}
        />
      </Card>
    </div>
  )
}
