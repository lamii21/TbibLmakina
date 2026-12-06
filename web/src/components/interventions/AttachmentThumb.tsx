import { useQuery } from '@tanstack/react-query'
import { ImageOff, Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import type { Attachment } from '@/lib/types'

interface AttachmentThumbProps {
  attachment: Attachment
  /** Charge l'URL signée (10 min) de la pièce jointe. */
  loadUrl: () => Promise<{ url: string }>
  label: string
}

/** Vignette d'une photo stockée dans MinIO ; l'URL signée est rechargée avant son expiration. */
export function AttachmentThumb({ attachment, loadUrl, label }: AttachmentThumbProps) {
  const { t } = useTranslation()
  const query = useQuery({
    queryKey: ['attachment-url', attachment.id],
    queryFn: loadUrl,
    staleTime: 8 * 60_000,
  })
  return (
    <figure className="flex flex-col gap-1">
      <div className="flex aspect-square items-center justify-center overflow-hidden rounded-md border bg-muted">
        {query.isPending && <Loader2 className="size-5 animate-spin text-muted-foreground" aria-hidden />}
        {query.isError && <ImageOff className="size-6 text-muted-foreground" aria-label={t('errors.generic')} />}
        {query.data && (
          <a href={query.data.url} target="_blank" rel="noreferrer" className="size-full">
            <img src={query.data.url} alt={label} className="size-full object-cover" loading="lazy" />
          </a>
        )}
      </div>
      <figcaption className="truncate text-xs text-muted-foreground">{label}</figcaption>
    </figure>
  )
}
