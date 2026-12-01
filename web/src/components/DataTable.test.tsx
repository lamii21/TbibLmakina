import { useState } from 'react'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { DataTable, type DataTableColumn, type SortState } from './DataTable'

interface Row {
  id: string
  code: string
  name: string
}

const ROWS: Row[] = [
  { id: '1', code: 'PRS-01', name: 'Presse 400 t' },
  { id: '2', code: 'CMP-01', name: 'Compresseur à vis' },
]

const COLUMNS: DataTableColumn<Row>[] = [
  { id: 'code', header: 'Code', sortField: 'code', cell: (r) => r.code },
  { id: 'name', header: 'Désignation', cell: (r) => r.name },
]

function Selectable({ onChange }: { onChange: (ids: string[]) => void }) {
  const [selected, setSelected] = useState<Set<string>>(new Set())
  return (
    <DataTable
      columns={COLUMNS}
      rows={ROWS}
      getRowId={(r) => r.id}
      emptyMessage="Vide"
      selection={{
        selected,
        rowLabel: (r) => r.code,
        onChange: (next) => {
          setSelected(next)
          onChange([...next])
        },
      }}
    />
  )
}

describe('DataTable', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it('affiche les lignes et le message vide', () => {
    const { rerender } = render(
      <DataTable columns={COLUMNS} rows={ROWS} getRowId={(r) => r.id} emptyMessage="Aucun équipement" />,
    )
    expect(screen.getByText('Presse 400 t')).toBeInTheDocument()
    expect(screen.getAllByRole('row')).toHaveLength(3)

    rerender(<DataTable columns={COLUMNS} rows={[]} getRowId={(r) => r.id} emptyMessage="Aucun équipement" />)
    expect(screen.getByText('Aucun équipement')).toBeInTheDocument()
  })

  it('affiche le chargement puis une erreur accessible', () => {
    const { rerender } = render(
      <DataTable columns={COLUMNS} rows={undefined} loading getRowId={(r) => r.id} emptyMessage="-" />,
    )
    expect(screen.getByText('Chargement…')).toBeInTheDocument()

    rerender(<DataTable columns={COLUMNS} rows={undefined} error="Serveur injoignable" getRowId={(r) => r.id} emptyMessage="-" />)
    expect(screen.getByRole('alert')).toHaveTextContent('Serveur injoignable')
  })

  it('inverse le sens du tri sur la colonne active et expose aria-sort', async () => {
    const onSortChange = vi.fn()
    const sort: SortState = { field: 'code', dir: 'asc' }
    render(
      <DataTable columns={COLUMNS} rows={ROWS} getRowId={(r) => r.id} emptyMessage="-" sort={sort}
        onSortChange={onSortChange} />,
    )

    expect(screen.getByRole('columnheader', { name: /Code/ })).toHaveAttribute('aria-sort', 'ascending')
    await userEvent.click(screen.getByRole('button', { name: /Code/ }))
    expect(onSortChange).toHaveBeenCalledWith({ field: 'code', dir: 'desc' })
    // Colonne non triable : pas de bouton.
    expect(screen.queryByRole('button', { name: /Désignation/ })).not.toBeInTheDocument()
  })

  it('sélectionne une ligne puis toute la page', async () => {
    const onChange = vi.fn()
    render(<Selectable onChange={onChange} />)

    await userEvent.click(screen.getByRole('checkbox', { name: 'Sélectionner PRS-01' }))
    expect(onChange).toHaveBeenLastCalledWith(['1'])
    expect(screen.getByRole('checkbox', { name: 'Tout sélectionner sur cette page' })).toHaveAttribute(
      'data-state', 'indeterminate')

    await userEvent.click(screen.getByRole('checkbox', { name: 'Tout sélectionner sur cette page' }))
    expect(onChange).toHaveBeenLastCalledWith(['1', '2'])

    await userEvent.click(screen.getByRole('checkbox', { name: 'Tout sélectionner sur cette page' }))
    expect(onChange).toHaveBeenLastCalledWith([])
  })

  it('pagine', async () => {
    const onPageChange = vi.fn()
    render(
      <DataTable columns={COLUMNS} rows={ROWS} getRowId={(r) => r.id} emptyMessage="-"
        pagination={{ page: 0, totalPages: 3, totalElements: 45, onPageChange }} />,
    )
    const footer = screen.getByText(/Page 1 sur 3/).parentElement!
    expect(within(footer).getByRole('button', { name: 'Précédent' })).toBeDisabled()
    await userEvent.click(within(footer).getByRole('button', { name: 'Suivant' }))
    expect(onPageChange).toHaveBeenCalledWith(1)
  })
})
