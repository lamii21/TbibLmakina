import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import type { WorkOrderDetail, WorkOrderParts } from '@/lib/types'
import { part, workOrder } from '@/test/fixtures'
import { STOREKEEPER_PERMISSIONS, TECHNICIAN_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { PartsTab } from './PartsTab'

const detail = { summary: workOrder({ status: 'IN_PROGRESS' }), tasks: { total: 0, done: 0, outOfRange: 0 } } as unknown as WorkOrderDetail

const parts = (overrides: Partial<WorkOrderParts> = {}): WorkOrderParts => ({
  workOrderId: 'wo1',
  status: 'IN_PROGRESS',
  lines: [{ partId: 'p1', reference: 'GRS-BRO-400', name: 'Graisse broche 400 g', unit: 'u', quantityReserved: 1,
    quantityIssued: 0, quantityAvailable: 3, cost: null }],
  movements: [],
  partsCost: null,
  can: { reserve: false, issue: true, giveBack: true, transfer: false },
  ...overrides,
})

describe('PartsTab de l’OT (EF-31, EF-33)', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })
  afterEach(() => vi.unstubAllGlobals())

  it('sort une pièce avec un id client et suit les capacités renvoyées par l’API', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input)
      if (url === '/api/work-orders/wo1/parts') return Promise.resolve(jsonResponse(parts()))
      if (url === '/api/work-orders/wo1/parts/issues' && init?.method === 'POST') {
        return Promise.resolve(jsonResponse({ movement: null, part: part({ quantityOnHand: 3 }), replayed: false }, 201))
      }
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<PartsTab detail={detail} />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })

    const row = (await screen.findByRole('link', { name: 'GRS-BRO-400' })).closest('tr')!
    // Technicien : pas de coût (KPI_READ_OWN), pas de réservation ni de transfert.
    expect(screen.queryByTestId('parts-cost')).not.toBeInTheDocument()
    expect(within(row).queryByRole('button', { name: 'Réserver' })).not.toBeInTheDocument()
    expect(within(row).queryByRole('button', { name: /Transférer/ })).not.toBeInTheDocument()
    // Rien de sorti : pas de retour possible.
    expect(within(row).queryByRole('button', { name: 'Retourner' })).not.toBeInTheDocument()

    await userEvent.click(within(row).getByRole('button', { name: 'Sortir' }))
    const dialog = await screen.findByRole('dialog')
    await userEvent.type(within(dialog).getByRole('textbox', { name: /Quantité/ }), '1')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Sortir' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')!
    const body = JSON.parse(String(post[1]!.body))
    expect(body).toMatchObject({ partId: 'p1', quantity: 1, reason: null })
    expect(body.id).toMatch(/^[0-9a-f-]{36}$/)
  })

  it('affiche le coût et propose au magasinier un transfert depuis un autre OT, motif obligatoire', async () => {
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input)
      if (url === '/api/work-orders/wo1/parts') {
        return Promise.resolve(jsonResponse(parts({ partsCost: 171, can: { reserve: false, issue: true, giveBack: true, transfer: true } })))
      }
      if (url === '/api/parts/p1/reservations') {
        return Promise.resolve(jsonResponse([
          { workOrderId: 'wo1', number: 'OT-2026-000001', status: 'IN_PROGRESS', title: 'x', plannedStart: null,
            equipmentCode: 'CAS-PRS-03', equipmentName: 'Presse', quantityReserved: 1 },
          { workOrderId: 'wo9', number: 'OT-2026-000009', status: 'PLANNED', title: 'Graissage', plannedStart: null,
            equipmentCode: 'TNG-CNV-02', equipmentName: 'Convoyeur', quantityReserved: 2 },
        ]))
      }
      if (url.endsWith('/reservation/transfer') && init?.method === 'POST') return Promise.resolve(jsonResponse(parts()))
      return Promise.resolve(jsonResponse({}, 404))
    })
    vi.stubGlobal('fetch', fetchMock)
    renderWithProviders(<PartsTab detail={detail} />, { user: fakeUser(['STOREKEEPER'], STOREKEEPER_PERMISSIONS) })

    expect(await screen.findByTestId('parts-cost')).toHaveTextContent('171')
    await userEvent.click(screen.getByRole('button', { name: /Transférer/ }))
    const dialog = await screen.findByRole('dialog')
    const source = within(dialog).getByRole('combobox', { name: /OT qui cède/ })
    // L'OT courant n'est pas une source possible.
    await waitFor(() => expect(within(source).getAllByRole('option')).toHaveLength(2))
    await userEvent.selectOptions(source, 'wo9')
    await userEvent.type(within(dialog).getByRole('textbox', { name: /Quantité/ }), '1')
    await userEvent.click(within(dialog).getByRole('button', { name: /Transférer/ }))
    expect(await within(dialog).findByText('Champ obligatoire')).toBeInTheDocument()

    await userEvent.type(within(dialog).getByRole('textbox', { name: /Motif/ }), 'Presse arrêtée')
    await userEvent.click(within(dialog).getByRole('button', { name: /Transférer/ }))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')!
    expect(String(post[0])).toBe('/api/work-orders/wo1/parts/p1/reservation/transfer')
    expect(JSON.parse(String(post[1]!.body))).toEqual({ fromWorkOrderId: 'wo9', quantity: 1, reason: 'Presse arrêtée' })
  })
})
