import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { part } from '@/test/fixtures'
import { STOREKEEPER_PERMISSIONS, TECHNICIAN_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { PartsPage } from './PartsPage'

const page = (content: unknown[]) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1, sort: 'reference,asc' })

function mockApi() {
  const fetchMock = vi.fn((input: RequestInfo | URL) => {
    const url = String(input)
    if (url.startsWith('/api/parts/warehouses')) return Promise.resolve(jsonResponse(['MAG-CAS', 'MAG-TNG']))
    if (url.startsWith('/api/parts')) {
      return Promise.resolve(jsonResponse(page([
        part(),
        part({ id: 'p2', reference: 'RLT-6205', name: 'Roulement 6205', category: 'BEARING', quantityOnHand: 2,
          quantityReserved: 1, quantityAvailable: 1, minStock: 2, belowMinimum: true }),
      ])))
    }
    return Promise.resolve(jsonResponse({}, 404))
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('PartsPage (EF-30)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('affiche le disponible, le réservé et l’état ; le magasinier voit le PMP et peut créer', async () => {
    mockApi()
    renderWithProviders(<PartsPage />, { user: fakeUser(['STOREKEEPER'], STOREKEEPER_PERMISSIONS) })

    expect(await screen.findByRole('link', { name: 'RLT-6205' })).toHaveAttribute('href', '/stock/parts/p2')
    expect(screen.getByText('1 u réservés sur 2 u')).toBeInTheDocument()
    expect(screen.getByText('Sous le seuil')).toBeInTheDocument()
    expect(screen.getByRole('columnheader', { name: /PMP/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Nouvelle pièce' })).toBeInTheDocument()
  })

  it('cache les coûts et la création au technicien', async () => {
    mockApi()
    renderWithProviders(<PartsPage />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })

    await screen.findByRole('link', { name: 'RLT-6205' })
    expect(screen.queryByRole('columnheader', { name: /PMP/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Nouvelle pièce' })).not.toBeInTheDocument()
  })

  it('filtre les pièces sous le seuil côté API', async () => {
    const fetchMock = mockApi()
    renderWithProviders(<PartsPage />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })
    await screen.findByRole('link', { name: 'RLT-6205' })

    await userEvent.click(screen.getByRole('checkbox', { name: 'Sous le seuil seulement' }))

    await waitFor(() =>
      expect(fetchMock.mock.calls.some(([url]) => String(url).includes('belowMinimum=true'))).toBe(true))
  })
})
