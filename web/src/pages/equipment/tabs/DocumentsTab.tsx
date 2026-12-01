import { useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ExternalLink, FileText, Image as ImageIcon, Loader2, Trash2, Upload } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { useAuth } from '@/auth/useAuth'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { DataTable, type DataTableColumn } from '@/components/DataTable'
import { FormField } from '@/components/FormField'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { equipmentApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { openInNewTab } from '@/lib/files'
import { formatBytes, formatDate } from '@/lib/format'
import { DOCUMENT_TYPES, type DocumentType, type EquipmentDocument } from '@/lib/types'

export const MAX_DOCUMENT_BYTES = 20 * 1024 * 1024
const ACCEPT = '.pdf,.png,.jpg,.jpeg,.webp,application/pdf,image/png,image/jpeg,image/webp'

/** Onglet Documents (EF-03) : notices PDF, schémas, photos, consignes de sécurité. */
export function DocumentsTab({ equipmentId }: { equipmentId: string }) {
  const { t, i18n } = useTranslation()
  const queryClient = useQueryClient()
  const { hasPermission } = useAuth()
  const canWrite = hasPermission('EQUIPMENT_WRITE')
  const fileInput = useRef<HTMLInputElement>(null)
  const [file, setFile] = useState<File | null>(null)
  const [docType, setDocType] = useState<DocumentType>('MANUAL')
  const [title, setTitle] = useState('')
  const [fileError, setFileError] = useState<string | undefined>()
  const [toDelete, setToDelete] = useState<EquipmentDocument | null>(null)

  const queryKey = ['equipment', equipmentId, 'documents']
  const documentsQuery = useQuery({ queryKey, queryFn: () => equipmentApi.documents(equipmentId) })

  const upload = useMutation({
    mutationFn: () => equipmentApi.uploadDocument(equipmentId, file!, docType, title),
    onSuccess: (doc) => {
      toast.success(t('equipment.documents.uploaded', { title: doc.title }))
      setFile(null)
      setTitle('')
      if (fileInput.current) fileInput.current.value = ''
      void queryClient.invalidateQueries({ queryKey })
    },
    onError: (error) => toast.error(errorMessage(error, t)),
  })
  const remove = useMutation({
    mutationFn: (doc: EquipmentDocument) => equipmentApi.removeDocument(equipmentId, doc.id),
    onSuccess: () => {
      setToDelete(null)
      void queryClient.invalidateQueries({ queryKey })
    },
    onError: (error) => toast.error(errorMessage(error, t)),
  })
  const open = (doc: EquipmentDocument) =>
    openInNewTab(async () => (await equipmentApi.documentUrl(equipmentId, doc.id)).url, doc.fileName).catch(
      (error: unknown) => toast.error(errorMessage(error, t)),
    )

  const chooseFile = (selected: File | null) => {
    setFileError(undefined)
    if (selected && selected.size > MAX_DOCUMENT_BYTES) {
      setFileError('errors.FILE_TOO_LARGE')
      setFile(null)
      return
    }
    setFile(selected)
    if (selected?.type.startsWith('image/')) setDocType('PHOTO')
  }

  const columns: DataTableColumn<EquipmentDocument>[] = [
    {
      id: 'title',
      header: t('equipment.documents.title'),
      cell: (doc) => (
        <span className="inline-flex items-center gap-2 font-medium">
          {doc.contentType.startsWith('image/') ? (
            <ImageIcon className="size-4 text-muted-foreground" aria-hidden />
          ) : (
            <FileText className="size-4 text-muted-foreground" aria-hidden />
          )}
          {doc.title}
        </span>
      ),
    },
    { id: 'type', header: t('equipment.documents.type'), cell: (doc) => t(`equipment.documents.types.${doc.docType}`) },
    {
      id: 'file',
      header: t('equipment.documents.file'),
      cell: (doc) => (
        <span className="text-muted-foreground" dir="ltr">
          {doc.fileName} · {formatBytes(doc.sizeBytes, i18n.resolvedLanguage)}
        </span>
      ),
    },
    { id: 'date', header: t('equipment.documents.addedOn'), cell: (doc) => formatDate(doc.createdAt, i18n.resolvedLanguage) },
    {
      id: 'actions',
      header: <span className="sr-only">{t('common.actions')}</span>,
      headerClassName: 'text-end',
      cell: (doc) => (
        <div className="flex justify-end gap-1">
          <Button variant="ghost" size="sm" onClick={() => void open(doc)} aria-label={t('equipment.documents.open', { title: doc.title })}>
            <ExternalLink className="size-4" aria-hidden />
          </Button>
          {canWrite && (
            <Button variant="ghost" size="sm" className="text-destructive" onClick={() => setToDelete(doc)}
              aria-label={t('equipment.documents.delete', { title: doc.title })}>
              <Trash2 className="size-4" aria-hidden />
            </Button>
          )}
        </div>
      ),
    },
  ]

  return (
    <div className="flex flex-col gap-4">
      {canWrite && (
        <Card>
          <CardHeader>
            <CardTitle className="text-base">{t('equipment.documents.add')}</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              className="grid items-start gap-4 md:grid-cols-[2fr_1fr_2fr_auto]"
              onSubmit={(event) => {
                event.preventDefault()
                if (file) upload.mutate()
              }}
            >
              <FormField id="documentFile" label={t('equipment.documents.file')} error={fileError}
                hint={t('equipment.documents.fileHint')}>
                <Input ref={fileInput} type="file" accept={ACCEPT}
                  onChange={(event) => chooseFile(event.target.files?.[0] ?? null)} />
              </FormField>
              <FormField id="documentType" label={t('equipment.documents.type')}>
                <NativeSelect value={docType} onChange={(event) => setDocType(event.target.value as DocumentType)}>
                  {DOCUMENT_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {t(`equipment.documents.types.${type}`)}
                    </option>
                  ))}
                </NativeSelect>
              </FormField>
              <FormField id="documentTitle" label={t('equipment.documents.title')}
                hint={t('equipment.documents.titleHint')}>
                <Input maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} />
              </FormField>
              <Button type="submit" className="md:mt-7" disabled={!file || upload.isPending}>
                {upload.isPending ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Upload className="size-4" aria-hidden />}
                {t('equipment.documents.upload')}
              </Button>
            </form>
          </CardContent>
        </Card>
      )}

      <Card>
        <DataTable
          caption={t('equipment.tabs.documents')}
          columns={columns}
          rows={documentsQuery.data}
          getRowId={(doc) => doc.id}
          loading={documentsQuery.isPending}
          error={documentsQuery.isError ? errorMessage(documentsQuery.error, t) : null}
          emptyMessage={t('equipment.documents.empty')}
        />
      </Card>

      <ConfirmDialog
        open={toDelete !== null}
        title={t('equipment.documents.deleteTitle')}
        description={t('equipment.documents.deleteConfirm', { title: toDelete?.title ?? '' })}
        confirmLabel={t('common.delete')}
        pending={remove.isPending}
        onOpenChange={(value) => !value && setToDelete(null)}
        onConfirm={() => toDelete && remove.mutate(toDelete)}
      />
    </div>
  )
}
