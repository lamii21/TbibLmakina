import type { ReactNode } from 'react'
import { cn } from '@/lib/utils'

export type StatusTone = 'success' | 'danger' | 'warning' | 'neutral' | 'info'

const TONES: Record<StatusTone, { badge: string; dot: string }> = {
  success: { badge: 'bg-success/10 text-success border-success/30', dot: 'bg-success' },
  danger: { badge: 'bg-destructive/10 text-destructive border-destructive/30', dot: 'bg-destructive' },
  warning: { badge: 'bg-warning/10 text-warning border-warning/30', dot: 'bg-brand-orange' },
  neutral: { badge: 'bg-muted text-muted-foreground border-border', dot: 'bg-muted-foreground' },
  info: { badge: 'bg-primary/10 text-primary border-primary/20', dot: 'bg-primary' },
}

interface StatusBadgeProps {
  tone: StatusTone
  children: ReactNode
  /** Pastille de couleur devant le libellé : la couleur ne porte jamais seule l'information. */
  dot?: boolean
  className?: string
}

/**
 * Badge de statut générique (équipement, DI, OT, stock...). La couleur suit le ton, le texte
 * reste toujours affiché (accessibilité : ne pas coder l'information par la seule couleur).
 */
export function StatusBadge({ tone, children, dot = true, className }: StatusBadgeProps) {
  const styles = TONES[tone]
  return (
    <span
      data-tone={tone}
      className={cn(
        'inline-flex items-center gap-1.5 whitespace-nowrap rounded-full border px-2.5 py-0.5 text-xs font-medium',
        styles.badge,
        className,
      )}
    >
      {dot && <span className={cn('size-2 rounded-full', styles.dot)} aria-hidden />}
      {children}
    </span>
  )
}
