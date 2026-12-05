import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { workRequest } from '@/test/fixtures'
import { MANAGER_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { WorkRequestsPage } from './WorkRequestsPage'

const page = (content: unknown[]) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1, sort: [] })

describe('WorkRequestsPage (boîte de réception)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('liste les DI à traiter et rejette avec un motif obligatoire', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input)
      if (url.startsWith('/api/work-requests/wr1/reject')) {
        return Promise.resolve(jsonResponse(workRequest({ status: 'REJECTED', rejectionReason: 'Doublon' })))
      }
      if (url.startsWith('/api/work-requests/wr1')) return Promise.resolve(jsonResponse(workRequest()))
      if (url.startsWith('/api/work-requests')) return Promise.resolve(jsonResponse(page([workRequest()])))
      void init
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<WorkRequestsPage />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })

    await userEvent.click(await screen.findByRole('button', { name: 'DI-2026-000042' }, { timeout: 5000 }))
    const listCall = fetchMock.mock.calls.map(([u]) => String(u)).find((u) => u.startsWith('/api/work-requests?'))!
    expect(decodeURIComponent(listCall)).toContain('status=NEW,ACCEPTED')

    const dialog = await screen.findByRole('dialog')
    expect(within(dialog).getByText('Machine à l\'arrêt')).toBeInTheDocument()
    await userEvent.click(within(dialog).getByRole('button', { name: 'Rejeter' }))
    await userEvent.click(within(dialog).getByRole('button', { name: 'Rejeter la demande' }))
    expect(within(dialog).getByText('Champ obligatoire')).toBeInTheDocument()

    await userEvent.type(within(dialog).getByLabelText(/Motif du rejet/), 'Doublon de DI-2026-000041')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Rejeter la demande' }))

    await waitFor(() => {
      const call = fetchMock.mock.calls.find(([u]) => String(u) === '/api/work-requests/wr1/reject')
      expect(JSON.parse(String(call?.[1]?.body))).toEqual({ reason: 'Doublon de DI-2026-000041', version: 0 })
    })
  })
})
