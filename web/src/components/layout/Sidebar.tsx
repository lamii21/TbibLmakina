import { useTranslation } from 'react-i18next'
import { NavLink } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import { visibleNavigation } from './navigation'

export function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
  const { t } = useTranslation()
  const { hasPermission } = useAuth()
  const sections = visibleNavigation(hasPermission)

  return (
    <nav aria-label={t('nav.label')} className="flex h-full flex-col gap-6 px-3 py-4">
      <div className="flex items-center gap-2 px-3">
        <img src="/favicon.svg" alt="" className="size-8" />
        <div className="leading-tight">
          <p className="text-base font-bold text-white">{t('app.name')}</p>
          <p className="text-xs text-white/60">{t('app.shortTagline')}</p>
        </div>
      </div>

      {sections.map((section, index) => (
        <div key={section.titleKey ?? index} className="flex flex-col gap-1">
          {section.titleKey && (
            <p className="px-3 pb-1 text-xs font-semibold uppercase tracking-wide text-white/50">{t(section.titleKey)}</p>
          )}
          {section.items.map((item) => {
            const Icon = item.icon
            if (item.comingSoon) {
              return (
                <span
                  key={item.to}
                  aria-disabled="true"
                  className="flex cursor-not-allowed items-center gap-3 rounded-md px-3 py-2 text-sm text-white/45"
                >
                  <Icon className="size-4 shrink-0" aria-hidden />
                  <span className="flex-1">{t(item.labelKey)}</span>
                  <Badge variant="muted" className="bg-white/10 text-white/60">
                    {t('nav.comingSoon')}
                  </Badge>
                </span>
              )
            }
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end ?? item.to === '/'}
                onClick={onNavigate}
                className={({ isActive }) =>
                  cn(
                    'flex items-center gap-3 rounded-md border-s-4 px-3 py-2 text-sm font-medium transition-colors',
                    isActive
                      ? 'border-brand-orange bg-white/10 text-white'
                      : 'border-transparent text-white/80 hover:bg-white/5 hover:text-white',
                  )
                }
              >
                <Icon className="size-4 shrink-0" aria-hidden />
                {t(item.labelKey)}
              </NavLink>
            )
          })}
        </div>
      ))}
    </nav>
  )
}
