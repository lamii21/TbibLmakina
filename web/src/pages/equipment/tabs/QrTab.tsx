import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Download, Printer } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useAuth } from '@/auth/useAuth'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { equipmentApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { useObjectUrl } from '@/lib/files'
import type { Equipment } from '@/lib/types'
import { PrintLabelsDialog } from '../PrintLabelsDialog'

/** Onglet QR code (EF-04) : aperçu, contenu, téléchargement et impression d'une étiquette unique. */
export function QrTab({ equipment }: { equipment: Equipment }) {
  const { t } = useTranslation()
  const { hasPermission } = useAuth()
  const [printOpen, setPrintOpen] = useState(false)
  // L'image est chargée avec le jeton d'accès (une balise <img src> ne pourrait pas l'envoyer).
  const qrQuery = useQuery({
    queryKey: ['equipment', equipment.id, 'qr'],
    queryFn: () => equipmentApi.qrCode(equipment.id, 480),
    staleTime: Infinity,
  })
  const imageUrl = useObjectUrl(qrQuery.data)
  const localhost = /\/\/(localhost|127\.0\.0\.1)[:/]/.test(equipment.qrUrl)

  return (
    <div className="grid gap-4 md:grid-cols-[auto_1fr]">
      <Card>
        <CardContent className="flex flex-col items-center gap-3 pt-6">
          {qrQuery.isError && (
            <p role="alert" className="text-sm text-destructive">
              {errorMessage(qrQuery.error, t)}
            </p>
          )}
          {imageUrl ? (
            <img src={imageUrl} alt={t('equipment.qr.alt', { code: equipment.code })} className="size-60 [image-rendering:pixelated]" />
          ) : (
            <div className="size-60 animate-pulse rounded-md bg-muted" aria-hidden />
          )}
          <p className="font-mono text-sm font-semibold">{equipment.code}</p>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t('equipment.qr.title')}</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <p className="text-sm text-muted-foreground">{t('equipment.qr.description')}</p>
          <dl className="grid gap-2 text-sm">
            <dt className="text-xs uppercase text-muted-foreground">{t('equipment.qr.content')}</dt>
            <dd className="break-all font-mono" dir="ltr">
              {equipment.qrUrl}
            </dd>
          </dl>
          {localhost && (
            <p role="note" className="rounded-md border border-warning/30 bg-warning/10 p-3 text-sm text-warning">
              {t('equipment.qr.localhostWarning')}
            </p>
          )}
          <div className="flex flex-wrap gap-2">
            {hasPermission('EQUIPMENT_WRITE') && (
              <Button variant="accent" onClick={() => setPrintOpen(true)}>
                <Printer className="size-4" aria-hidden />
                {t('equipment.qr.printOne')}
              </Button>
            )}
            {imageUrl && (
              <Button variant="outline" asChild>
                <a href={imageUrl} download={`qr-${equipment.code}.png`}>
                  <Download className="size-4" aria-hidden />
                  {t('equipment.qr.download')}
                </a>
              </Button>
            )}
          </div>
        </CardContent>
      </Card>

      <PrintLabelsDialog
        key={printOpen ? 'open' : 'closed'}
        open={printOpen}
        equipmentIds={[equipment.id]}
        onOpenChange={setPrintOpen}
      />
    </div>
  )
}
