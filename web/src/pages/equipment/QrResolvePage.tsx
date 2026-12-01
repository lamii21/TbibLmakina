import { useQuery } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, Navigate, useParams } from 'react-router-dom'
import { equipmentApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'

/**
 * Cible des QR codes imprimés (/q/:token) : retrouve l'équipement et ouvre sa fiche. Le portail
 * opérateur (phase 3) remplacera cette redirection par le formulaire de demande d'intervention.
 */
export function QrResolvePage() {
  const { token } = useParams() as { token: string }
  const { t } = useTranslation()
  const query = useQuery({ queryKey: ['equipment', 'qr', token], queryFn: () => equipmentApi.byQrToken(token), retry: false })

  if (query.isSuccess) {
    return <Navigate to={`/equipment/${query.data.id}`} replace />
  }
  if (query.isError) {
    return (
      <div className="mx-auto flex max-w-md flex-col gap-3 p-8 text-center">
        <h1 className="text-xl font-semibold">{t('equipment.qr.unknownTitle')}</h1>
        <p role="alert" className="text-muted-foreground">
          {errorMessage(query.error, t)}
        </p>
        <Link to="/equipment" className="text-sm underline">
          {t('equipment.backToList')}
        </Link>
      </div>
    )
  }
  return (
    <div className="flex items-center justify-center gap-2 p-8 text-muted-foreground" role="status">
      <Loader2 className="size-5 animate-spin" aria-hidden />
      {t('equipment.qr.resolving')}
    </div>
  )
}
