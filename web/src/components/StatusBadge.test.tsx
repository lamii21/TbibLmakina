import { render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it } from 'vitest'
import i18n from '@/i18n'
import { EquipmentStatusBadge } from './equipment/EquipmentStatusBadge'
import { StatusBadge } from './StatusBadge'

describe('StatusBadge', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it('garde toujours un libellé texte en plus de la couleur', () => {
    render(<StatusBadge tone="warning">En attente de pièce</StatusBadge>)
    expect(screen.getByText('En attente de pièce')).toHaveAttribute('data-tone', 'warning')
  })

  it.each([
    ['RUNNING', 'En marche', 'success'],
    ['DOWN', 'En panne', 'danger'],
    ['UNDER_MAINTENANCE', 'En maintenance', 'warning'],
    ['OUT_OF_SERVICE', 'Hors service', 'neutral'],
  ] as const)('EF-07 : %s → « %s » (%s)', (status, label, tone) => {
    render(<EquipmentStatusBadge status={status} />)
    expect(screen.getByText(label)).toHaveAttribute('data-tone', tone)
  })

  it('est traduit en arabe', async () => {
    await i18n.changeLanguage('ar')
    render(<EquipmentStatusBadge status="DOWN" />)
    expect(screen.getByText('معطل')).toBeInTheDocument()
  })
})
