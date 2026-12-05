import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { WorkRequestStatusBadge } from '@/components/interventions/InterventionBadges'
import { Card, CardContent } from '@/components/ui/card'
import { workRequestsApi } from '@/lib/endpoints'
import { errorMessage } from '@/lib/errors'
import { formatDateTime } from '@/lib/format'

/** Suivi des demandes de l'opérateur connecté (règle « les siennes », appliquée par l'API). */
export function MyWorkRequests() {
  const { t, i18n } = useTranslation()
  const query = useQuery({
    queryKey: ['work-requests', 'mine'],
    queryFn: () => workRequestsApi.search({ mine: true, page: 0, size: 20, sort: 'createdAt,desc' }),
    refetchInterval: 30_000,
  })

  return (
    <section aria-labelledby="myRequestsTitle" className="flex flex-col gap-3">
      <h2 id="myRequestsTitle" className="text-lg font-bold text-brand-navy">
        {t('portal.myRequests')}
      </h2>
      {query.isPending && <p className="text-muted-foreground">{t('common.loading')}</p>}
      {query.isError && (
        <p role="alert" className="text-destructive">
          {errorMessage(query.error, t)}
        </p>
      )}
      {query.data?.content.length === 0 && <p className="text-muted-foreground">{t('portal.noRequests')}</p>}
      <ul className="flex flex-col gap-3">
        {query.data?.content.map((request) => (
          <li key={request.id}>
            <Card>
              <CardContent className="flex flex-col gap-1 pt-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-semibold" dir="ltr">
                    {request.number}
                  </span>
                  <WorkRequestStatusBadge status={request.status} />
                </div>
                <p>
                  <span dir="ltr">{request.equipment.code}</span> · {request.equipment.name}
                </p>
                <p className="line-clamp-2 text-sm text-muted-foreground">{request.description}</p>
                <p className="text-xs text-muted-foreground">{formatDateTime(request.createdAt, i18n.resolvedLanguage)}</p>
                {request.status === 'REJECTED' && request.rejectionReason && (
                  <p className="rounded-md bg-muted p-2 text-sm">
                    {t('portal.rejectedBecause', { reason: request.rejectionReason })}
                  </p>
                )}
                {request.workOrder && (
                  <p className="text-sm text-success">{t('portal.convertedTo', { number: request.workOrder.number })}</p>
                )}
              </CardContent>
            </Card>
          </li>
        ))}
      </ul>
    </section>
  )
}
