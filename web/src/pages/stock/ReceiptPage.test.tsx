import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { part } from '@/test/fixtures'
import { STOREKEEPER_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { ReceiptPage } from './ReceiptPage'

describe('ReceiptPage (EF-31)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('retrouve la pièce scannée, enregistre une entrée idempotente et la liste dans la session', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input)
      if (url === '/api/parts/by-reference/GRS-BRO-400') return Promise.resolve(jsonResponse(part()))
      if (url === '/api/stock/receipts' && init?.method === 'POST') {
        const body = JSON.parse(String(init.body))
        return Promise.resolve(jsonResponse({
          movement: { id: body.id, partId: 'p1', partReference: 'GRS-BRO-400', partName: 'Graisse', type: 'RECEIPT',
            quantity: 6, signedQuantity: 6, unitCost: 90, value: 540, workOrder: null, purchaseRequest: null,
            performedBy: null, occurredAt: '2026-12-07T09:00:00Z', reason: null, createdAt: '2026-12-07T09:00:00Z' },
          part: part({ quantityOnHand: 10 }),
          replayed: false,
        }, 201))
      }
      return Promise.resolve(jsonResponse({ code: 'RESOURCE_NOT_FOUND' }, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<ReceiptPage />, { user: fakeUser(['STOREKEEPER'], STOREKEEPER_PERMISSIONS) })

    // Une douchette tape la référence puis Entrée.
    await userEvent.type(screen.getByRole('textbox', { name: /Référence de la pièce/ }), 'GRS-BRO-400{Enter}')
    const quantity = await screen.findByRole('textbox', { name: /Quantité reçue/ })
    expect(screen.getByRole('textbox', { name: /Prix unitaire/ })).toHaveValue('85.5')
    await userEvent.type(quantity, '6')
    await userEvent.clear(screen.getByRole('textbox', { name: /Prix unitaire/ }))
    await userEvent.type(screen.getByRole('textbox', { name: /Prix unitaire/ }), '90')
    await userEvent.click(screen.getByRole('button', { name: "Enregistrer l'entrée" }))

    await waitFor(() => expect(screen.getByRole('list', { name: 'Entrées de cette session' })).toHaveTextContent('GRS-BRO-400'))
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')!
    const body = JSON.parse(String(post[1]!.body))
    expect(body).toMatchObject({ partId: 'p1', quantity: 6, unitCost: 90, reason: null })
    expect(body.id).toMatch(/^[0-9a-f-]{36}$/)
    // Prêt pour le scan suivant.
    expect(screen.queryByRole('textbox', { name: /Quantité reçue/ })).not.toBeInTheDocument()
  })

  it('propose les pièces proches quand la référence exacte est inconnue', async () => {
    vi.stubGlobal('fetch', vi.fn((input: RequestInfo | URL) => {
      const url = String(input)
      if (url.startsWith('/api/parts/by-reference/')) return Promise.resolve(jsonResponse({ code: 'RESOURCE_NOT_FOUND' }, 404))
      if (url.startsWith('/api/parts?')) {
        return Promise.resolve(jsonResponse({
          content: [part(), part({ id: 'p2', reference: 'GRS-BRO-800', name: 'Graisse broche 800 g' })],
          page: 0, size: 5, totalElements: 2, totalPages: 1, sort: 'reference,asc',
        }))
      }
      return Promise.resolve(jsonResponse({}, 404))
    }))
    renderWithProviders(<ReceiptPage />, { user: fakeUser(['STOREKEEPER'], STOREKEEPER_PERMISSIONS) })

    await userEvent.type(screen.getByRole('textbox', { name: /Référence de la pièce/ }), 'GRS-BRO{Enter}')
    expect(await screen.findByText('Plusieurs pièces correspondent :')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /GRS-BRO-800/ }))
    expect(await screen.findByRole('textbox', { name: /Quantité reçue/ })).toBeInTheDocument()
  })
})
