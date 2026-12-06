import { act, fireEvent, screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { workOrder } from '@/test/fixtures'
import { renderWithProviders } from '@/test/utils'
import { WorkOrderKanban } from './WorkOrderKanban'

const COLUMNS = ['NEW', 'PLANNED', 'IN_PROGRESS', 'WAITING_PARTS', 'DONE', 'CLOSED'] as const

describe('WorkOrderKanban', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it('grise pendant le glisser les colonnes que allowedTransitions interdit', async () => {
    const order = workOrder({ status: 'PLANNED', allowedTransitions: ['IN_PROGRESS', 'CANCELLED'] })
    renderWithProviders(<WorkOrderKanban columns={COLUMNS} orders={[order]} onMove={vi.fn()} />)
    const column = (name: string) => screen.getByRole('listitem', { name: new RegExp(`^${name} :`) })

    expect(column('Planifié')).toHaveAttribute('data-state', 'idle')

    // Saisie au clavier (Espace), comme le ferait un utilisateur sans souris.
    const card = screen.getByRole('button', { name: /OT-2026-000001/ })
    card.focus()
    fireEvent.keyDown(card, { key: ' ', code: 'Space' })

    expect(column('Planifié')).toHaveAttribute('data-state', 'current')
    expect(column('En cours')).toHaveAttribute('data-state', 'allowed')
    for (const forbidden of ['Nouveau', 'En attente de pièce', 'Terminé', 'Clôturé']) {
      expect(column(forbidden)).toHaveAttribute('data-state', 'forbidden')
      expect(column(forbidden)).toHaveAttribute('aria-disabled', 'true')
      expect(within(column(forbidden)).getByText('Transition impossible')).toBeInTheDocument()
    }

    // Pendant le glisser, dnd-kit écoute le clavier sur le document (abonnement différé d'un tick).
    await act(() => new Promise((resolve) => setTimeout(resolve, 0)))
    fireEvent.keyDown(document, { key: 'Escape', code: 'Escape' })
    expect(column('Terminé')).toHaveAttribute('data-state', 'idle')
  })

  it("ne rend pas déplaçable un OT sans transition possible pour l'utilisateur", () => {
    const order = workOrder({ status: 'CLOSED', allowedTransitions: [] })
    renderWithProviders(<WorkOrderKanban columns={COLUMNS} orders={[order]} onMove={vi.fn()} />)
    expect(screen.getByRole('button', { name: /OT-2026-000001/ })).toHaveAttribute('aria-disabled', 'true')
  })
})
