import { Loader2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'

/** Repli de Suspense pendant le chargement du morceau JavaScript d'une page (code splitting par route). */
export function PageLoading() {
  const { t } = useTranslation()
  return (
    <div className="flex items-center gap-2 p-8 text-muted-foreground" role="status">
      <Loader2 className="size-5 animate-spin" aria-hidden />
      {t('common.loading')}
    </div>
  )
}
