import { useTranslation } from 'react-i18next'
import { Checkbox } from '@/components/ui/checkbox'
import type { Technician } from '@/lib/types'

interface TechnicianPickerProps {
  technicians: Technician[]
  selected: string[]
  onChange: (ids: string[]) => void
  lead?: string | null
  onLeadChange?: (id: string | null) => void
}

/** Choix des techniciens affectés (10 au plus) et, en option, du chef d'intervention. */
export function TechnicianPicker({ technicians, selected, onChange, lead, onLeadChange }: TechnicianPickerProps) {
  const { t } = useTranslation()
  if (technicians.length === 0) {
    return <p className="text-sm text-muted-foreground">{t('workOrders.noTechnicians')}</p>
  }
  return (
    <ul className="grid max-h-48 gap-2 overflow-y-auto sm:grid-cols-2">
      {technicians.map((tech) => {
        const checked = selected.includes(tech.id)
        return (
          <li key={tech.id} className="flex items-center gap-2 text-sm">
            <label className="flex flex-1 items-center gap-2">
              <Checkbox
                checked={checked}
                disabled={!checked && selected.length >= 10}
                onCheckedChange={(value) => {
                  const next = value === true ? [...selected, tech.id] : selected.filter((id) => id !== tech.id)
                  onChange(next)
                  if (value !== true && lead === tech.id) onLeadChange?.(null)
                }}
              />
              {tech.name}
              {tech.siteCode && <span className="text-xs text-muted-foreground">({tech.siteCode})</span>}
            </label>
            {onLeadChange && checked && (
              <label className="flex items-center gap-1 text-xs text-muted-foreground">
                <input
                  type="radio"
                  name="leadTechnician"
                  checked={lead === tech.id}
                  onChange={() => onLeadChange(tech.id)}
                />
                {t('workOrders.lead')}
              </label>
            )}
          </li>
        )
      })}
    </ul>
  )
}
