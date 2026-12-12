import { Suspense, useState } from 'react'
import { LogOut, Menu } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Outlet } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { LanguageSwitcher } from '@/components/LanguageSwitcher'
import { PageLoading } from '@/components/PageLoading'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { AlertsBadge } from './AlertsBadge'
import { SyncConflictsBadge } from './SyncConflictsBadge'
import { NotificationBell } from './NotificationBell'
import { Sidebar } from './Sidebar'

export function AppLayout() {
  const { t } = useTranslation()
  const { user, logout } = useAuth()
  const [mobileOpen, setMobileOpen] = useState(false)

  return (
    <div className="min-h-screen md:flex">
      {/* Menu latéral : fixe sur tablette/ordinateur, tiroir sur mobile. */}
      <aside
        className={cn(
          'fixed inset-y-0 start-0 z-40 w-64 shrink-0 bg-brand-navy md:static md:block',
          mobileOpen ? 'block' : 'hidden',
        )}
      >
        <Sidebar onNavigate={() => setMobileOpen(false)} />
      </aside>
      {mobileOpen && (
        <div className="fixed inset-0 z-30 bg-black/40 md:hidden" aria-hidden onClick={() => setMobileOpen(false)} />
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center gap-3 border-b-4 border-brand-orange bg-card px-4 py-2">
          <Button
            variant="ghost"
            size="sm"
            className="md:hidden"
            aria-label={t('nav.openMenu')}
            onClick={() => setMobileOpen(true)}
          >
            <Menu className="size-5" aria-hidden />
          </Button>
          <div className="flex-1" />
          <AlertsBadge />
          <SyncConflictsBadge />
          <NotificationBell />
          <LanguageSwitcher />
          {user && (
            <div className="hidden text-end text-sm leading-tight sm:block">
              <p className="font-semibold">
                {user.firstName} {user.lastName}
              </p>
              <p className="text-xs text-muted-foreground">
                {user.roles.map((role) => t(`roles.${role}`)).join(', ')}
              </p>
            </div>
          )}
          <Button variant="outline" size="sm" onClick={() => void logout()}>
            <LogOut className="size-4 rtl:rotate-180" aria-hidden />
            <span className="hidden sm:inline">{t('auth.logout')}</span>
          </Button>
        </header>
        <main className="flex-1 p-4 md:p-6">
          {/* La page se charge dans le layout déjà affiché (menu, en-tête). */}
          <Suspense fallback={<PageLoading />}>
            <Outlet />
          </Suspense>
        </main>
      </div>
    </div>
  )
}
