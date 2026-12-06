import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Camera, Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { SignaturePad } from '@/components/SignaturePad'
import { AttachmentThumb } from '@/components/interventions/AttachmentThumb'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { workOrdersApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime } from '@/lib/format'
import type { AttachmentKind, WorkOrderDetail } from '@/lib/types'
import type { WorkOrderRights } from '../WorkOrderDetailPage'
import { workOrderKey } from '../useWorkOrderMutation'

const SECTIONS: AttachmentKind[] = ['PHOTO_BEFORE', 'PHOTO_AFTER', 'SIGNATURE']

/** Photos avant / après et signature (EF-15), stockées dans MinIO, en ajout seul (§7.1). */
export function PhotosTab({ detail, rights }: { detail: WorkOrderDetail; rights: WorkOrderRights }) {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  const order = detail.summary
  const editable = rights.execute && order.status !== 'CLOSED' && order.status !== 'CANCELLED'
  const [signature, setSignature] = useState<Blob | null>(null)

  const upload = useMutation({
    mutationFn: ({ file, kind }: { file: Blob; kind: AttachmentKind }) =>
      workOrdersApi.upload(order.id, file, kind, kind === 'SIGNATURE' ? 'signature.png' : undefined),
    onSuccess: (_, { kind }) => {
      toast.success(t(`workOrders.photos.uploaded.${kind}`))
      if (kind === 'SIGNATURE') setSignature(null)
      void queryClient.invalidateQueries({ queryKey: workOrderKey(order.id) })
    },
    onError: (error) => toast.error(errorMessage(error, t)),
  })

  return (
    <div className="flex flex-col gap-4">
      {SECTIONS.map((kind) => {
        const items = detail.attachments.filter((a) => a.kind === kind)
        return (
          <Card key={kind}>
            <CardContent className="flex flex-col gap-3 pt-6">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="font-semibold">{t(`workOrders.photos.kinds.${kind}`)}</h2>
                {editable && kind !== 'SIGNATURE' && (
                  <label className="inline-flex h-9 cursor-pointer items-center gap-2 rounded-md border bg-card px-3 text-sm font-medium hover:bg-muted focus-within:ring-2 focus-within:ring-ring">
                    {upload.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Camera className="size-4" aria-hidden />}
                    {t('workOrders.photos.add')}
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      capture="environment"
                      className="sr-only"
                      onChange={(event) => {
                        const file = event.target.files?.[0]
                        if (file) upload.mutate({ file, kind })
                        event.target.value = ''
                      }}
                    />
                  </label>
                )}
              </div>
              {items.length === 0 && <p className="text-sm text-muted-foreground">{t('workOrders.photos.empty')}</p>}
              {items.length > 0 && (
                <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-6">
                  {items.map((attachment) => (
                    <AttachmentThumb
                      key={attachment.id}
                      attachment={attachment}
                      label={formatDateTime(attachment.createdAt, i18n.resolvedLanguage)}
                      loadUrl={() => workOrdersApi.attachmentUrl(order.id, attachment.id)}
                    />
                  ))}
                </div>
              )}
              {kind === 'SIGNATURE' && editable && (
                <div className="flex flex-col gap-2">
                  <p className="text-sm text-muted-foreground">{t('workOrders.signature.hint')}</p>
                  <SignaturePad onChange={setSignature} />
                  <div>
                    <Button
                      size="sm"
                      disabled={!signature || upload.isPending}
                      onClick={() => signature && upload.mutate({ file: signature, kind: 'SIGNATURE' })}
                    >
                      {t('workOrders.signature.save')}
                    </Button>
                  </div>
                </div>
              )}
            </CardContent>
          </Card>
        )
      })}
    </div>
  )
}
