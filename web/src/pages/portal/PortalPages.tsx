import { useQuery } from '@tanstack/react-query'
import { Loader2, QrCode } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, Navigate, useLocation, useParams } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { Card, CardContent } from '@/components/ui/card'
import { equipmentApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { MyWorkRequests } from './MyWorkRequests'
import { PinLoginPanel } from './PinLoginPanel'
import { PortalShell } from './PortalShell'
import { WorkRequestWizard } from './WorkRequestWizard'

function Loading({ label }: { label: string }) {
  return (
    <div className="flex items-center justify-center gap-2 p-8 text-muted-foreground" role="status">
      <Loader2 className="size-5 animate-spin" aria-hidden />
      {label}
    </div>
  )
}

/**
 * Cible des QR codes imprimés : http://PUBLIC_HOST:3000/q/<qrToken>. Un opérateur se connecte
 * par matricule + PIN puis signale la panne de cette machine. Un utilisateur qui ne peut pas
 * créer de DI (responsable, direction) est renvoyé vers la fiche de l'équipement.
 */
export function QrPortalPage() {
  const { token } = useParams() as { token: string }
  const { t } = useTranslation()
  const { status, hasPermission, user } = useAuth()
  const location = useLocation()
  const canReport = hasPermission('WORK_REQUEST_CREATE')
  const query = useQuery({
    queryKey: ['equipment', 'qr', token],
    queryFn: () => equipmentApi.byQrToken(token),
    enabled: status === 'authenticated',
    retry: false,
  })

  if (status === 'loading') return <Loading label={t('common.loading')} />
  if (status === 'anonymous') {
    return (
      <PortalShell>
        <PinLoginPanel from={location.pathname} />
      </PortalShell>
    )
  }
  if (query.isError) {
    return (
      <PortalShell>
        <Card>
          <CardContent className="flex flex-col gap-3 pt-6 text-center">
            <h1 className="text-xl font-semibold">{t('equipment.qr.unknownTitle')}</h1>
            <p role="alert" className="text-muted-foreground">
              {errorMessage(query.error, t)}
            </p>
            <Link to="/portal" className="underline">
              {t('portal.myRequests')}
            </Link>
          </CardContent>
        </Card>
      </PortalShell>
    )
  }
  if (!query.data) return <Loading label={t('equipment.qr.resolving')} />
  if (!canReport) {
    return <Navigate to={`/equipment/${query.data.id}`} replace />
  }
  return (
    <PortalShell>
      <WorkRequestWizard
        key={query.data.id}
        equipment={query.data}
        qrToken={token}
        showEquipmentLink={user?.authMethod !== 'PIN' && hasPermission('EQUIPMENT_READ')}
      />
    </PortalShell>
  )
}

/** Accueil du portail (/portal) : connexion par PIN, puis suivi des demandes de l'opérateur. */
export function PortalHomePage() {
  const { t } = useTranslation()
  const { status, hasPermission } = useAuth()

  if (status === 'loading') return <Loading label={t('common.loading')} />
  if (status === 'anonymous') {
    return (
      <PortalShell>
        <PinLoginPanel from="/portal" />
      </PortalShell>
    )
  }
  // Le responsable traite les DI dans le back-office.
  if (hasPermission('WORK_REQUEST_READ_ALL')) return <Navigate to="/work-requests" replace />
  return (
    <PortalShell>
      <Card>
        <CardContent className="flex items-center gap-4 pt-6">
          <QrCode className="size-12 shrink-0 text-brand-orange" aria-hidden />
          <p className="text-base">{t('portal.scanHint')}</p>
        </CardContent>
      </Card>
      <MyWorkRequests />
    </PortalShell>
  )
}
