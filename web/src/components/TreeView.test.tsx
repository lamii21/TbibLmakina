import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { TreeView, type TreeNodeData } from './TreeView'

const NODES: TreeNodeData[] = [
  {
    id: 'site',
    label: 'Casablanca',
    textValue: 'Casablanca',
    children: [
      {
        id: 'line',
        label: 'Ligne 1',
        textValue: 'Ligne 1',
        children: [
          {
            id: 'press',
            label: 'Presse',
            textValue: 'Presse',
            children: [{ id: 'pump', label: 'Pompe hydraulique', textValue: 'Pompe hydraulique' }],
          },
        ],
      },
    ],
  },
]

describe('TreeView', () => {
  it('affiche les niveaux dépliés par défaut, sans limite de profondeur', async () => {
    render(<TreeView nodes={NODES} label="Arborescence" defaultExpandedIds={['site', 'line']} />)

    expect(screen.getByRole('tree', { name: 'Arborescence' })).toBeInTheDocument()
    expect(screen.getByRole('treeitem', { name: 'Presse' })).toHaveAttribute('aria-level', '3')
    expect(screen.queryByRole('treeitem', { name: 'Pompe hydraulique' })).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('treeitem', { name: 'Presse' }).querySelector('button')!)
    expect(screen.getByRole('treeitem', { name: 'Pompe hydraulique' })).toHaveAttribute('aria-level', '4')
  })

  it('se pilote au clavier (flèches, Entrée)', async () => {
    const onSelect = vi.fn()
    render(<TreeView nodes={NODES} label="Arborescence" onSelect={onSelect} />)
    const site = screen.getByRole('treeitem', { name: 'Casablanca' })
    site.focus()

    await userEvent.keyboard('{ArrowRight}')
    expect(site).toHaveAttribute('aria-expanded', 'true')
    await userEvent.keyboard('{ArrowDown}')
    expect(screen.getByRole('treeitem', { name: 'Ligne 1' })).toHaveFocus()
    await userEvent.keyboard('{Enter}')
    expect(onSelect).toHaveBeenCalledWith('line')
    await userEvent.keyboard('{ArrowLeft}')
    expect(site).toHaveFocus()
    await userEvent.keyboard('{ArrowLeft}')
    expect(site).toHaveAttribute('aria-expanded', 'false')
  })
})
