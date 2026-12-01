import type { ReactNode } from 'react'
import { ArrowDown, ArrowUp, ArrowUpDown } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { cn } from '@/lib/utils'

export interface DataTableColumn<T> {
  id: string
  header: ReactNode
  cell: (row: T) => ReactNode
  /** Propriété de tri envoyée à l'API (liste blanche côté serveur) ; absente = non triable. */
  sortField?: string
  className?: string
  headerClassName?: string
}

export interface SortState {
  field: string
  dir: 'asc' | 'desc'
}

export interface DataTablePagination {
  page: number
  totalPages: number
  totalElements: number
  onPageChange: (page: number) => void
}

export interface DataTableSelection<T> {
  selected: ReadonlySet<string>
  onChange: (selected: Set<string>) => void
  /** Nom lisible de la ligne, pour le libellé accessible de sa case à cocher. */
  rowLabel: (row: T) => string
}

interface DataTableProps<T> {
  columns: DataTableColumn<T>[]
  rows: T[] | undefined
  getRowId: (row: T) => string
  loading?: boolean
  /** Message d'erreur déjà traduit. */
  error?: string | null
  emptyMessage: ReactNode
  sort?: SortState
  onSortChange?: (sort: SortState) => void
  pagination?: DataTablePagination
  selection?: DataTableSelection<T>
  /** Légende pour les lecteurs d'écran. */
  caption?: string
  rowClassName?: (row: T) => string | undefined
}

/**
 * Tableau de données réutilisable : tri serveur, pagination, sélection multiple et états
 * chargement / erreur / vide. Les données viennent d'une PageResponse de l'API.
 */
export function DataTable<T>({
  columns,
  rows,
  getRowId,
  loading,
  error,
  emptyMessage,
  sort,
  onSortChange,
  pagination,
  selection,
  caption,
  rowClassName,
}: DataTableProps<T>) {
  const { t } = useTranslation()
  const colSpan = columns.length + (selection ? 1 : 0)
  const pageIds = (rows ?? []).map(getRowId)
  const selectedOnPage = selection ? pageIds.filter((id) => selection.selected.has(id)).length : 0
  const allChecked = pageIds.length > 0 && selectedOnPage === pageIds.length
  const headerChecked = allChecked ? true : selectedOnPage > 0 ? 'indeterminate' : false

  const toggleAll = () => {
    if (!selection) return
    const next = new Set(selection.selected)
    pageIds.forEach((id) => (allChecked ? next.delete(id) : next.add(id)))
    selection.onChange(next)
  }

  const toggleRow = (id: string, checked: boolean) => {
    if (!selection) return
    const next = new Set(selection.selected)
    if (checked) next.add(id)
    else next.delete(id)
    selection.onChange(next)
  }

  const header = (column: DataTableColumn<T>) => {
    if (!column.sortField || !onSortChange) {
      return (
        <TableHead key={column.id} className={column.headerClassName}>
          {column.header}
        </TableHead>
      )
    }
    const active = sort?.field === column.sortField
    const Icon = !active ? ArrowUpDown : sort.dir === 'asc' ? ArrowUp : ArrowDown
    return (
      <TableHead
        key={column.id}
        className={column.headerClassName}
        aria-sort={active ? (sort.dir === 'asc' ? 'ascending' : 'descending') : 'none'}
      >
        <button
          type="button"
          className="inline-flex items-center gap-1 uppercase"
          onClick={() =>
            onSortChange({
              field: column.sortField!,
              dir: active && sort.dir === 'asc' ? 'desc' : 'asc',
            })
          }
        >
          {column.header}
          <Icon className="size-3.5" aria-hidden />
        </button>
      </TableHead>
    )
  }

  const message = (content: ReactNode, className?: string, role?: string) => (
    <TableRow>
      <TableCell colSpan={colSpan} className={cn('text-center text-muted-foreground', className)} role={role}>
        {content}
      </TableCell>
    </TableRow>
  )

  return (
    <div>
      <Table>
        {caption && <caption className="sr-only">{caption}</caption>}
        <TableHeader>
          <TableRow>
            {selection && (
              <TableHead className="w-10">
                <Checkbox
                  checked={headerChecked}
                  onCheckedChange={toggleAll}
                  disabled={pageIds.length === 0}
                  aria-label={t('table.selectAll')}
                />
              </TableHead>
            )}
            {columns.map(header)}
          </TableRow>
        </TableHeader>
        <TableBody>
          {loading && !rows && message(t('common.loading'))}
          {error && message(error, 'text-destructive', 'alert')}
          {!error && rows?.length === 0 && message(emptyMessage)}
          {rows?.map((row) => {
            const id = getRowId(row)
            const checked = selection?.selected.has(id) ?? false
            return (
              <TableRow key={id} data-state={checked ? 'selected' : undefined} className={cn(
                checked && 'bg-accent/5', rowClassName?.(row))}>
                {selection && (
                  <TableCell className="w-10">
                    <Checkbox
                      checked={checked}
                      onCheckedChange={(value) => toggleRow(id, value === true)}
                      aria-label={t('table.selectRow', { name: selection.rowLabel(row) })}
                    />
                  </TableCell>
                )}
                {columns.map((column) => (
                  <TableCell key={column.id} className={column.className}>
                    {column.cell(row)}
                  </TableCell>
                ))}
              </TableRow>
            )
          })}
        </TableBody>
      </Table>

      {pagination && pagination.totalPages > 1 && (
        <div className="flex items-center justify-between gap-3 border-t p-3 text-sm">
          <span className="text-muted-foreground">
            {t('common.pageOf', {
              page: pagination.page + 1,
              total: pagination.totalPages,
              count: pagination.totalElements,
            })}
          </span>
          <div className="flex gap-2">
            <Button
              variant="outline"
              size="sm"
              disabled={pagination.page === 0}
              onClick={() => pagination.onPageChange(pagination.page - 1)}
            >
              {t('common.previous')}
            </Button>
            <Button
              variant="outline"
              size="sm"
              disabled={pagination.page + 1 >= pagination.totalPages}
              onClick={() => pagination.onPageChange(pagination.page + 1)}
            >
              {t('common.next')}
            </Button>
          </div>
        </div>
      )}
    </div>
  )
}
