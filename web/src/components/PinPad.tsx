import { Delete } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { cn } from '@/lib/utils'

interface PinPadProps {
  value: string
  onChange: (value: string) => void
  length?: number
  disabled?: boolean
  /** Identifiant du libellé qui décrit le PIN (accessibilité). */
  labelledBy?: string
}

const KEYS = ['1', '2', '3', '4', '5', '6', '7', '8', '9']

/**
 * Pavé numérique à gros boutons (portail opérateur, utilisable avec des gants). Les chiffres
 * restent en ordre « téléphone » et en chiffres latins, y compris en arabe (RTL).
 */
export function PinPad({ value, onChange, length = 4, disabled, labelledBy }: PinPadProps) {
  const { t } = useTranslation()
  const press = (digit: string) => {
    if (!disabled && value.length < length) onChange(value + digit)
  }
  const keyClass =
    'flex h-16 items-center justify-center rounded-xl border-2 bg-card text-2xl font-semibold shadow-sm ' +
    'active:bg-muted focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-ring disabled:opacity-50'

  return (
    <div className="flex flex-col items-center gap-5">
      <div
        role="img"
        aria-labelledby={labelledBy}
        aria-label={labelledBy ? undefined : t('portal.pinEntered', { count: value.length, total: length })}
        className="flex gap-4"
        dir="ltr"
      >
        {Array.from({ length }, (_, i) => (
          <span
            key={i}
            data-filled={i < value.length}
            className={cn(
              'size-5 rounded-full border-2 border-brand-navy',
              i < value.length && 'bg-brand-navy',
            )}
          />
        ))}
      </div>
      <p className="sr-only" aria-live="polite">
        {t('portal.pinEntered', { count: value.length, total: length })}
      </p>
      <div className="grid w-full max-w-xs grid-cols-3 gap-3" dir="ltr">
        {KEYS.map((digit) => (
          <button key={digit} type="button" className={keyClass} disabled={disabled} onClick={() => press(digit)}>
            {digit}
          </button>
        ))}
        <span aria-hidden />
        <button type="button" className={keyClass} disabled={disabled} onClick={() => press('0')}>
          0
        </button>
        <button
          type="button"
          className={keyClass}
          disabled={disabled || value.length === 0}
          aria-label={t('portal.pinDelete')}
          onClick={() => onChange(value.slice(0, -1))}
        >
          <Delete className="size-7" aria-hidden />
        </button>
      </div>
    </div>
  )
}
