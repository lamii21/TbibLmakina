import { cloneElement, isValidElement, type ReactElement, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { Label } from '@/components/ui/label'
import { cn } from '@/lib/utils'

interface FieldControlProps {
  id?: string
  'aria-invalid'?: boolean
  'aria-describedby'?: string
  'aria-required'?: boolean
}

interface FormFieldProps {
  /** Identifiant du contrôle : relie le libellé, l'aide et l'erreur. */
  id: string
  label: ReactNode
  /** Clé i18n (ex. « validation.required ») ou message déjà traduit. */
  error?: string
  hint?: ReactNode
  required?: boolean
  className?: string
  /** Un seul contrôle (Input, NativeSelect, textarea...) : id et attributs ARIA lui sont ajoutés. */
  children: ReactElement<FieldControlProps>
}

/**
 * Champ de formulaire accessible : libellé, contrôle, aide et message d'erreur reliés par
 * aria-describedby. Fonctionne avec react-hook-form : <FormField ...><Input {...register('x')} /></FormField>.
 */
export function FormField({ id, label, error, hint, required, className, children }: FormFieldProps) {
  const { t } = useTranslation()
  const hintId = hint ? `${id}-hint` : undefined
  const errorId = error ? `${id}-error` : undefined
  const describedBy = [hintId, errorId].filter(Boolean).join(' ') || undefined

  const control = isValidElement(children)
    ? cloneElement(children, {
        id,
        'aria-invalid': error ? true : undefined,
        'aria-describedby': describedBy,
        'aria-required': required || undefined,
      })
    : children

  return (
    <div className={cn('flex flex-col gap-2', className)}>
      <Label htmlFor={id}>
        {label}
        {required && (
          <span className="ms-0.5 text-destructive" aria-hidden>
            *
          </span>
        )}
      </Label>
      {control}
      {hint && (
        <p id={hintId} className="text-xs text-muted-foreground">
          {hint}
        </p>
      )}
      {error && (
        <p id={errorId} className="text-sm text-destructive">
          {t(error)}
        </p>
      )}
    </div>
  )
}
