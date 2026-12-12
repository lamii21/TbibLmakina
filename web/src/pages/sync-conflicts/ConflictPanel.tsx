import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { toast } from 'sonner'
import { FormField } from '@/components/FormField'
import { StatusBadge } from '@/components/StatusBadge'
import { WorkOrderStatusBadge } from '@/components/interventions/InterventionBadges'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Textarea } from '@/components/ui/textarea'
import { syncConflictsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { ApiError } from '@/lib/http'
import { formatDateTime } from '@/lib/format'
import { SYNC_CONFLICT_TONES, commentRequired, conflictFamily, effectKey } from '@/lib/syncConflicts'
import type { FailureCodeRef, SyncConflict, SyncConflictResolution } from '@/lib/types'
import { AdditionConflict } from './AdditionConflict'
import { FieldConflict } from './FieldConflict'
import { Ltr } from './Ltr'
import { TransitionConflict } from './TransitionConflict'

const RESOLUTIONS: SyncConflictResolution[] = ['KEEP_SERVER', 'TAKE_MOBILE']

/** Détail d'un conflit et décision du responsable (ADR 0015) : l'effet exact est écrit sous chaque bouton. */
export function ConflictPanel({
  conflict,
  codes,
  onClose,
}: {
  conflict: SyncConflict
  codes: Map<string, FailureCodeRef>
  onClose: () => void
}) {
  const { t, i18n } = useTranslation()
  const lang = i18n.resolvedLanguage
  const queryClient = useQueryClient()
  const [comment, setComment] = useState('')
  const [missingComment, setMissingComment] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const family = conflictFamily(conflict.kind)
  const open = conflict.status === 'OPEN'

  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ['sync-conflicts'] })
    void queryClient.invalidateQueries({ queryKey: ['work-orders'] })
  }
  const resolve = useMutation({
    mutationFn: (resolution: SyncConflictResolution) =>
      syncConflictsApi.resolve(conflict.id, {
        resolution,
        comment: comment.trim() || null,
        version: conflict.version,
      }),
    onSuccess: () => {
      toast.success(t('syncConflicts.resolved'))
      setError(null)
      refresh()
    },
    onError: (e) => {
      setError(errorMessage(e, t))
      // Tranché ailleurs ou modifié entre-temps : la liste est relue.
      if (e instanceof ApiError && (e.status === 409 || e.status === 404)) refresh()
    },
  })

  const decide = (resolution: SyncConflictResolution) => {
    if (commentRequired(conflict.kind, resolution) && !comment.trim()) {
      setMissingComment(true)
      return
    }
    setMissingComment(false)
    resolve.mutate(resolution)
  }

  return (
    <Card aria-labelledby={`conflict-${conflict.id}`}>
      <CardHeader className="flex flex-row flex-wrap items-start justify-between gap-2">
        <div className="flex flex-col gap-1">
          <CardTitle id={`conflict-${conflict.id}`} className="flex flex-wrap items-center gap-2 text-base">
            <StatusBadge tone={SYNC_CONFLICT_TONES[conflict.kind]}>{t(`syncConflicts.kinds.${conflict.kind}`)}</StatusBadge>
            <Link to={`/work-orders/${conflict.workOrderId}`} className="underline">
              <Ltr>{conflict.workOrderNumber}</Ltr>
            </Link>
            {conflict.workOrderStatus && <WorkOrderStatusBadge status={conflict.workOrderStatus} />}
          </CardTitle>
          <p className="text-sm text-muted-foreground">
            <Ltr>{conflict.equipmentCode}</Ltr> · <bdi>{conflict.technician?.name ?? '—'}</bdi> ·{' '}
            <bdi>{formatDateTime(conflict.createdAt, lang)}</bdi>
          </p>
        </div>
        <Button variant="ghost" size="sm" onClick={onClose}>
          {t('common.close')}
        </Button>
      </CardHeader>
      <CardContent className="flex flex-col gap-4">
        <p className="text-sm text-muted-foreground">{t(`syncConflicts.explain.${conflict.kind}`)}</p>
        {family === 'field' && <FieldConflict conflict={conflict} codes={codes} />}
        {family === 'transition' && <TransitionConflict conflict={conflict} />}
        {family === 'addition' && <AdditionConflict conflict={conflict} />}

        {open ? (
          <>
            <FormField
              id={`comment-${conflict.id}`}
              label={t('syncConflicts.comment')}
              hint={family === 'transition' ? t('syncConflicts.commentRequiredHint') : t('syncConflicts.commentHint')}
              error={missingComment ? 'errors.reasons.COMMENT_REQUIRED' : undefined}
            >
              <Textarea value={comment} maxLength={2000} onChange={(e) => setComment(e.target.value)} />
            </FormField>
            <div className="grid gap-3 sm:grid-cols-2">
              {RESOLUTIONS.map((resolution) => (
                <div key={resolution} className="flex flex-col gap-1">
                  <Button
                    variant={resolution === 'TAKE_MOBILE' ? 'accent' : 'outline'}
                    disabled={resolve.isPending}
                    onClick={() => decide(resolution)}
                    aria-describedby={`effect-${conflict.id}-${resolution}`}
                  >
                    {t(`syncConflicts.resolutions.${resolution}`)}
                  </Button>
                  <p id={`effect-${conflict.id}-${resolution}`} className="text-xs text-muted-foreground">
                    {t(`syncConflicts.effects.${effectKey(conflict, resolution)}`)}
                    {resolution === 'TAKE_MOBILE' && conflict.kind === 'CANCELLED_WORK' && conflict.linkedAdditions > 0 && (
                      <> {t('syncConflicts.effects.cancelled.linked', { count: conflict.linkedAdditions })}</>
                    )}
                  </p>
                </div>
              ))}
            </div>
            {error && (
              <p role="alert" className="text-sm text-destructive">
                {error}
              </p>
            )}
          </>
        ) : (
          <div className="rounded-md bg-muted p-3 text-sm">
            <p>
              {t('syncConflicts.resolvedBy', {
                resolution: t(`syncConflicts.resolutions.${conflict.resolution}`),
                name: conflict.resolvedBy?.name ?? '—',
                date: formatDateTime(conflict.resolvedAt, lang),
              })}
            </p>
            {conflict.resolutionComment && <p className="mt-1">« {conflict.resolutionComment} »</p>}
          </div>
        )}
      </CardContent>
    </Card>
  )
}
