import { Route, Routes } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { LanguageSwitcher } from '@/components/LanguageSwitcher'
import { HomePage } from '@/pages/HomePage'

export function App() {
  const { t } = useTranslation()

  return (
    <div className="min-h-screen">
      <header className="border-b-4 border-brand-orange bg-brand-navy text-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-6 py-3">
          <span className="text-lg font-bold">{t('app.name')}</span>
          <LanguageSwitcher />
        </div>
      </header>
      <Routes>
        <Route path="/" element={<HomePage />} />
      </Routes>
    </div>
  )
}
