import type { ReactNode } from 'react'
import { LogOut } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { LanguageSwitcher } from '@/components/LanguageSwitcher'
import { Button } from '@/components/ui/button'

/** Mise en page du portail opérateur (téléphone) : en-tête compact, contenu centré, gros boutons. */
export function PortalShell({ children }: { children: ReactNode }) {
  const { t } = useTranslation()
  const { user, logout } = useAuth()
  return (
    <div className="flex min-h-screen flex-col bg-muted/40">
      <header className="flex items-center gap-2 border-b-4 border-brand-orange bg-brand-navy px-3 py-2 text-white">
        <Link to="/portal" className="flex items-center gap-2">
          <img src="/favicon.svg" alt="" className="size-8" />
          <span className="leading-tight">
            <span className="block font-bold">{t('app.name')}</span>
            <span className="block text-xs text-white/70">{t('portal.title')}</span>
          </span>
        </Link>
        <div className="flex-1" />
        <LanguageSwitcher className="flex gap-1 [&_button]:text-white" />
        {user && (
          <Button
            variant="ghost"
            size="sm"
            className="text-white hover:bg-white/10"
            onClick={() => void logout()}
            aria-label={t('portal.switchOperator')}
            title={t('portal.switchOperator')}
          >
            <LogOut className="size-5 rtl:rotate-180" aria-hidden />
          </Button>
        )}
      </header>
      {user && (
        <p className="bg-card px-4 py-1.5 text-sm text-muted-foreground">
          {t('portal.connectedAs', { name: `${user.firstName} ${user.lastName}` })}
          {/* Séparateur hors de l'isolat LTR : en arabe, le matricule reste à gauche du nom. */}
          {user.employeeNumber && (
            <>
              {' · '}
              <bdi dir="ltr">{user.employeeNumber}</bdi>
            </>
          )}
        </p>
      )}
      <main className="mx-auto flex w-full max-w-lg flex-1 flex-col gap-4 p-4">{children}</main>
    </div>
  )
}
