import { useState } from 'react'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'
import i18n from '@/i18n'
import type { RoutineStep } from '@/lib/preventive'
import { RoutineEditor } from './RoutineEditor'

const step = (key: string, label: string): RoutineStep => ({ key, type: 'CHECK', label, unit: '', minValue: '', maxValue: '' })

function Harness({ initial }: { initial: RoutineStep[] }) {
  const [steps, setSteps] = useState(initial)
  return (
    <>
      <RoutineEditor steps={steps} onChange={setSteps} errors={{}} />
      <output data-testid="order">{steps.map((s) => s.label || s.type).join('|')}</output>
    </>
  )
}

describe('RoutineEditor (EF-23)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it('réordonne les étapes au clavier avec les boutons monter / descendre', async () => {
    render(<Harness initial={[step('a', 'Purger'), step('b', 'Graisser'), step('c', 'Serrer')]} />)

    expect(screen.getByRole('button', { name: "Monter l'étape 1" })).toBeDisabled()
    expect(screen.getByRole('button', { name: "Descendre l'étape 3" })).toBeDisabled()
    await userEvent.click(screen.getByRole('button', { name: "Descendre l'étape 1" }))
    expect(screen.getByTestId('order')).toHaveTextContent('Graisser|Purger|Serrer')
    await userEvent.click(screen.getByRole('button', { name: "Monter l'étape 3" }))
    expect(screen.getByTestId('order')).toHaveTextContent('Graisser|Serrer|Purger')
  })

  it("ajoute une mesure avec ses seuils et supprime une étape", async () => {
    render(<Harness initial={[step('a', 'Purger')]} />)

    await userEvent.click(screen.getByRole('button', { name: 'Mesure' }))
    const list = screen.getByRole('list', { name: 'Gamme opératoire' })
    expect(within(list).getAllByRole('listitem')).toHaveLength(2)
    expect(screen.getByRole('textbox', { name: "Minimum de l'étape 2" })).toBeInTheDocument()
    expect(screen.queryByRole('textbox', { name: "Minimum de l'étape 1" })).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: "Supprimer l'étape 1" }))
    expect(screen.getByTestId('order')).toHaveTextContent('MEASURE')
  })

  it('poignée de glisser-déposer accessible au clavier', () => {
    render(<Harness initial={[step('a', 'Purger')]} />)
    expect(screen.getByRole('button', { name: "Déplacer l'étape 1" })).toHaveAttribute('aria-roledescription')
  })
})
