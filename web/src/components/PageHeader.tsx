import { Fragment, type ReactNode } from 'react'
import { ChevronRight } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { cn } from '@/lib/utils'

export interface Breadcrumb {
  label: ReactNode
  /** Lien ; absent pour l'élément courant. */
  to?: string
}

interface PageHeaderProps {
  title: ReactNode
  description?: ReactNode
  breadcrumbs?: Breadcrumb[]
  /** Boutons d'action alignés en fin de ligne (à droite en français, à gauche en arabe). */
  actions?: ReactNode
  /** Contenu affiché à côté du titre (badge de statut, par exemple). */
  titleAddon?: ReactNode
  className?: string
}

/** En-tête standard d'une page du back-office : fil d'Ariane, titre, sous-titre et actions. */
export function PageHeader({ title, description, breadcrumbs, actions, titleAddon, className }: PageHeaderProps) {
  const { t } = useTranslation()
  return (
    <div className={cn('flex flex-col gap-2', className)}>
      {breadcrumbs && breadcrumbs.length > 0 && (
        <nav aria-label={t('common.breadcrumb')}>
          <ol className="flex flex-wrap items-center gap-1 text-sm text-muted-foreground">
            {breadcrumbs.map((crumb, index) => (
              <Fragment key={index}>
                {index > 0 && <ChevronRight className="size-3.5 rtl:rotate-180" aria-hidden />}
                <li>
                  {crumb.to ? (
                    <Link to={crumb.to} className="hover:text-foreground hover:underline">
                      {crumb.label}
                    </Link>
                  ) : (
                    <span aria-current="page">{crumb.label}</span>
                  )}
                </li>
              </Fragment>
            ))}
          </ol>
        </nav>
      )}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-2xl font-bold text-brand-navy">{title}</h1>
            {titleAddon}
          </div>
          {description && <p className="text-sm text-muted-foreground">{description}</p>}
        </div>
        {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
      </div>
    </div>
  )
}
