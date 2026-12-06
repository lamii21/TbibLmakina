import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { KANBAN_SHOW_FINISHED_KEY } from '@/lib/preferences'
import { workOrder } from '@/test/fixtures'
import { MANAGER_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { WorkOrdersPage } from './WorkOrdersPage'

const page = (content: unknown[]) => ({ content, page: 0, size: 100, totalElements: content.length, totalPages: 1, sort: [] })

describe('WorkOrdersPage (Kanban)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
    window.localStorage.removeItem(KANBAN_SHOW_FINISHED_KEY)
  })
  afterEach(() => {
    vi.unstubAllGlobals()
    window.localStorage.removeItem(KANBAN_SHOW_FINISHED_KEY)
  })

  it('masque Clôturé et Annulé par défaut, puis mémorise le choix « Afficher les OT terminés »', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL) => {
      const url = String(input)
      if (url.startsWith('/api/work-orders')) return Promise.resolve(jsonResponse(page([workOrder()])))
      if (url.startsWith('/api/technicians')) return Promise.resolve(jsonResponse([]))
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    const statusesRequested = () =>
      fetchMock.mock.calls
        .map(([u]) => decodeURIComponent(String(u)))
        .filter((u) => u.startsWith('/api/work-orders?'))
        .map((u) => new URLSearchParams(u.split('?')[1]).get('status'))
    renderWithProviders(<WorkOrdersPage />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })

    const kanban = await screen.findByRole('list', { name: /Kanban/ })
    expect(kanban.querySelectorAll('section')).toHaveLength(5)
    expect(screen.queryByRole('listitem', { name: /^Clôturé :/ })).not.toBeInTheDocument()
    expect(statusesRequested().at(-1)).toBe('NEW,PLANNED,IN_PROGRESS,WAITING_PARTS,DONE')

    const toggle = screen.getByRole('button', { name: 'Afficher les OT terminés' })
    expect(toggle).toHaveAttribute('aria-pressed', 'false')
    await userEvent.click(toggle)

    expect(toggle).toHaveAttribute('aria-pressed', 'true')
    expect(await screen.findByRole('listitem', { name: /^Clôturé :/ })).toBeInTheDocument()
    expect(screen.getByRole('listitem', { name: /^Annulé :/ })).toBeInTheDocument()
    expect(window.localStorage.getItem(KANBAN_SHOW_FINISHED_KEY)).toBe('true')
    await waitFor(() => expect(statusesRequested().at(-1)).toBe('NEW,PLANNED,IN_PROGRESS,WAITING_PARTS,DONE,CLOSED,CANCELLED'))
  })
})
