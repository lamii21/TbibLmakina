import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/button'

export function NotFoundPage() {
  const { t } = useTranslation()
  return (
    <div className="mx-auto max-w-xl p-8 text-center">
      <h1 className="text-xl font-semibold">{t('errors.notFoundTitle')}</h1>
      <Button asChild variant="outline" className="mt-4">
        <Link to="/">{t('common.backHome')}</Link>
      </Button>
    </div>
  )
}
