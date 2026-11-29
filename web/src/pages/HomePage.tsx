import { useQuery } from '@tanstack/react-query'
import { CheckCircle2, Loader2, XCircle } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { fetchHealth } from '@/lib/api'

export function HomePage() {
  const { t } = useTranslation()
  const health = useQuery({
    queryKey: ['health'],
    queryFn: ({ signal }) => fetchHealth(signal),
    refetchInterval: 15_000,
  })

  return (
    <main className="mx-auto flex max-w-3xl flex-col gap-6 p-6">
      <section className="text-center">
        <h1 className="text-3xl font-bold text-brand-navy">{t('app.name')}</h1>
        <p className="mt-2 text-muted-foreground">{t('app.tagline')}</p>
        <p className="mt-1 text-sm italic text-brand-orange">« {t('app.slogan')} »</p>
      </section>

      <Card>
        <CardHeader>
          <CardTitle>{t('health.title')}</CardTitle>
          {health.data && <CardDescription>{t('health.version', { version: health.data.version })}</CardDescription>}
        </CardHeader>
        <CardContent>
          {health.isPending && (
            <p className="flex items-center gap-2 text-muted-foreground">
              <Loader2 className="size-5 animate-spin" aria-hidden />
              {t('health.checking')}
            </p>
          )}

          {health.isSuccess && (
            <div className="flex flex-col gap-1">
              <p className="flex items-center gap-2 text-lg font-semibold text-success" role="status">
                <CheckCircle2 className="size-6" aria-hidden />
                {t('health.connected')}
              </p>
              <p className="text-sm text-muted-foreground">
                {t('health.database', { status: health.data.database })}
              </p>
            </div>
          )}

          {health.isError && (
            <div className="flex flex-wrap items-center justify-between gap-3">
              <p className="flex items-center gap-2 text-lg font-semibold text-destructive" role="alert">
                <XCircle className="size-6" aria-hidden />
                {t('health.disconnected')}
              </p>
              <Button variant="outline" onClick={() => void health.refetch()}>
                {t('health.retry')}
              </Button>
            </div>
          )}
        </CardContent>
      </Card>
    </main>
  )
}
