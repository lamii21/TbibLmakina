import { screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { SyncConflictsBadge } from '@/components/layout/SyncConflictsBadge'
import i18n from '@/i18n'
import { MANAGER_PERMISSIONS, TECHNICIAN_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { SyncConflictsBanner } from './SyncConflictsBanner'

const count = (n: number) => ({ content: [], page: 0, size: 1, totalElements: n, totalPages: n, sort: [] })

describe('Pastille et bandeau des conflits de synchronisation', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('la pastille compte les conflits ouverts du site et mène à la page', async () => {
    const fetchMock = vi.fn(() => Promise.resolve(jsonResponse(count(3))))
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<SyncConflictsBadge />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })

    const link = await screen.findByRole('link', { name: 'Conflits de synchronisation (3 ouverts)' })
    expect(link).toHaveAttribute('href', '/sync-conflicts')
    const query = new URLSearchParams(String((fetchMock.mock.calls[0] as unknown[])[0]).split('?')[1])
    expect(query.get('status')).toBe('OPEN')
  })

  it("n'affiche rien au technicien ni sans conflit", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(jsonResponse(count(0))))
    vi.stubGlobal('fetch', fetchMock)
    const { unmount } = renderWithProviders(<SyncConflictsBadge />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })
    expect(fetchMock).not.toHaveBeenCalled()
    expect(screen.queryByRole('link')).not.toBeInTheDocument()
    unmount()

    renderWithProviders(<SyncConflictsBadge />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })
    await vi.waitFor(() => expect(fetchMock).toHaveBeenCalled())
    expect(screen.queryByRole('link')).not.toBeInTheDocument()
  })

  it("le bandeau de la fiche OT renvoie vers la liste filtrée sur l'OT", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(jsonResponse(count(2))))
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<SyncConflictsBanner workOrderId="wo1" />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })

    expect(await screen.findByText('2 conflits de synchronisation ouverts sur cet OT.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Voir les conflits' })).toHaveAttribute('href', '/sync-conflicts?workOrderId=wo1')
    const query = new URLSearchParams(String((fetchMock.mock.calls[0] as unknown[])[0]).split('?')[1])
    expect(query.get('workOrderId')).toBe('wo1')
  })
})
