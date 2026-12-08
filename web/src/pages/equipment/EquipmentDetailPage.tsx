import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { PageHeader } from '@/components/PageHeader'
import { EquipmentStatusBadge } from '@/components/equipment/EquipmentStatusBadge'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { equipmentApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { DocumentsTab } from './tabs/DocumentsTab'
import { HistoryTab } from './tabs/HistoryTab'
import { InfoTab } from './tabs/InfoTab'
import { MetersTab } from './tabs/MetersTab'
import { PartsTab } from './tabs/PartsTab'
import { PreventiveTab } from './tabs/PreventiveTab'
import { QrTab } from './tabs/QrTab'

const TABS = ['info', 'documents', 'meters', 'preventive', 'parts', 'history', 'qr'] as const
type TabId = (typeof TABS)[number]

/** Fiche équipement (« dossier médical ») : onglets synchronisés avec ?tab= pour partager un lien. */
export function EquipmentDetailPage() {
  const { id } = useParams() as { id: string }
  const { t } = useTranslation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const canWrite = hasPermission('EQUIPMENT_WRITE')
  const [searchParams, setSearchParams] = useSearchParams()
  const requested = searchParams.get('tab')
  const tab: TabId = (TABS as readonly string[]).includes(requested ?? '') ? (requested as TabId) : 'info'
  const [confirmDelete, setConfirmDelete] = useState(false)

  const query = useQuery({ queryKey: ['equipment', id], queryFn: () => equipmentApi.get(id) })

  const remove = useMutation({
    mutationFn: () => equipmentApi.remove(id),
    onSuccess: () => {
      toast.success(t('equipment.deleted'))
      void queryClient.invalidateQueries({ queryKey: ['equipment'] })
      void queryClient.invalidateQueries({ queryKey: ['equipment-tree'] })
      navigate('/equipment')
    },
    onError: (error) => {
      setConfirmDelete(false)
      toast.error(errorMessage(error, t))
    },
  })

  if (query.isPending) {
    return <p className="text-muted-foreground">{t('common.loading')}</p>
  }
  if (query.isError) {
    return (
      <div className="flex flex-col gap-3">
        <p role="alert" className="text-destructive">
          {errorMessage(query.error, t)}
        </p>
        <Link to="/equipment" className="text-sm underline">
          {t('equipment.backToList')}
        </Link>
      </div>
    )
  }
  const equipment = query.data

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title={equipment.name}
        titleAddon={<EquipmentStatusBadge status={equipment.status} />}
        description={
          <span>
            <span className="font-mono">{equipment.code}</span> · {t(`equipment.family.${equipment.family}`)}
          </span>
        }
        breadcrumbs={[
          { label: t('equipment.title'), to: '/equipment' },
          { label: equipment.site.name },
          { label: equipment.area.name },
          ...(equipment.parent ? [{ label: equipment.parent.code, to: `/equipment/${equipment.parent.id}` }] : []),
          { label: equipment.code },
        ]}
        actions={
          canWrite && (
            <>
              <Button variant="outline" asChild>
                <Link to={`/equipment/${equipment.id}/edit`}>
                  <Pencil className="size-4" aria-hidden />
                  {t('common.edit')}
                </Link>
              </Button>
              <Button variant="outline" className="text-destructive" onClick={() => setConfirmDelete(true)}>
                <Trash2 className="size-4" aria-hidden />
                {t('common.delete')}
              </Button>
            </>
          )
        }
      />

      <Tabs
        value={tab}
        onValueChange={(value) => setSearchParams(value === 'info' ? {} : { tab: value }, { replace: true })}
      >
        <TabsList aria-label={t('equipment.tabs.label')}>
          {TABS.filter((id) => (id !== 'preventive' || hasPermission('PREVENTIVE_READ')) && (id !== 'parts' || hasPermission('STOCK_READ'))).map((id) => (
            <TabsTrigger key={id} value={id}>
              {t(`equipment.tabs.${id}`)}
            </TabsTrigger>
          ))}
        </TabsList>
        <TabsContent value="info">
          <InfoTab equipment={equipment} />
        </TabsContent>
        <TabsContent value="documents">
          <DocumentsTab equipmentId={equipment.id} />
        </TabsContent>
        <TabsContent value="meters">
          <MetersTab equipmentId={equipment.id} />
        </TabsContent>
        <TabsContent value="preventive">
          {hasPermission('PREVENTIVE_READ') ? (
            <PreventiveTab equipmentId={equipment.id} />
          ) : (
            <p className="text-muted-foreground">{t('errors.ACCESS_DENIED')}</p>
          )}
        </TabsContent>
        <TabsContent value="parts">
          {hasPermission('STOCK_READ') ? (
            <PartsTab equipmentId={equipment.id} />
          ) : (
            <p className="text-muted-foreground">{t('errors.ACCESS_DENIED')}</p>
          )}
        </TabsContent>
        <TabsContent value="history">
          <HistoryTab equipmentId={equipment.id} />
        </TabsContent>
        <TabsContent value="qr">
          <QrTab equipment={equipment} />
        </TabsContent>
      </Tabs>

      <ConfirmDialog
        open={confirmDelete}
        title={t('equipment.deleteTitle')}
        description={t('equipment.deleteConfirm', { code: equipment.code })}
        confirmLabel={t('common.delete')}
        pending={remove.isPending}
        onOpenChange={setConfirmDelete}
        onConfirm={() => remove.mutate()}
      />
    </div>
  )
}
