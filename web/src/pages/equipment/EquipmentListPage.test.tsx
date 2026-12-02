import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import type { Equipment, EquipmentTreeNode, PageResponse } from '@/lib/types'
import {
  MANAGER_PERMISSIONS,
  TECHNICIAN_PERMISSIONS,
  fakeUser,
  jsonResponse,
  renderWithProviders,
} from '@/test/utils'
import { EquipmentListPage } from './EquipmentListPage'

const site = { id: 's1', code: 'CAS', name: 'Usine de Casablanca' }
const workshop = { id: 'w1', code: 'EMB', name: 'Emboutissage' }
const line = { id: 'l1', code: 'L1', name: 'Ligne presses 1' }

function equipment(id: string, code: string, name: string, status: Equipment['status']): Equipment {
  return {
    id, code, name, family: 'PRESS', brand: 'Schuler', model: null, serialNumber: null, commissioningDate: null,
    criticality: 'A', status, productionValuePerHour: null, warrantyEndDate: null, site, workshop, area: line,
    parent: null, supplier: null, qrToken: 'tok' + id, qrUrl: 'http://192.168.1.25:3000/q/tok' + id,
    createdAt: '2026-11-30T10:00:00Z', updatedAt: '2026-11-30T10:00:00Z', version: 0,
  }
}

const PAGE: PageResponse<Equipment> = {
  content: [
    equipment('e1', 'PRS-01', 'Presse Schuler 400 t', 'RUNNING'),
    equipment('e2', 'PRS-02', 'Presse Aida 250 t', 'DOWN'),
  ],
  page: 0, size: 20, totalElements: 2, totalPages: 1, sort: ['code,asc'],
}

const TREE: EquipmentTreeNode[] = [
  {
    ...site, type: 'SITE', status: null, criticality: null, children: [
      {
        ...workshop, type: 'WORKSHOP', status: null, criticality: null, children: [
          {
            ...line, type: 'LINE', status: null, criticality: null, children: [
              { id: 'e1', code: 'PRS-01', name: 'Presse Schuler 400 t', type: 'EQUIPMENT', status: 'RUNNING', criticality: 'A', children: [] },
            ],
          },
        ],
      },
    ],
  },
]

function mockApi() {
  const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
    const url = String(input)
    if (url.startsWith('/api/equipment/tree')) return Promise.resolve(jsonResponse(TREE))
    if (url.startsWith('/api/equipment/labels')) {
      return Promise.resolve(new Response('%PDF-1.7', { status: 200, headers: { 'Content-Type': 'application/pdf' } }))
    }
    if (url.startsWith('/api/equipment')) return Promise.resolve(jsonResponse(PAGE))
    if (url.startsWith('/api/sites')) return Promise.resolve(jsonResponse({ ...PAGE, content: [{ ...site, city: null, address: null, version: 0 }] }))
    if (url.startsWith('/api/areas')) return Promise.resolve(jsonResponse({ ...PAGE, content: [] }))
    void init
    return Promise.resolve(jsonResponse({}, 404))
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

const equipmentCalls = (fetchMock: ReturnType<typeof mockApi>) =>
  fetchMock.mock.calls.map(([url]) => String(url)).filter((url) => url.startsWith('/api/equipment?'))

describe('EquipmentListPage', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it("affiche l'arborescence et le tableau avec les badges de statut", async () => {
    mockApi()
    renderWithProviders(<EquipmentListPage />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })

    const row = (await screen.findByRole('link', { name: 'Presse Aida 250 t' })).closest('tr')!
    expect(within(row).getByText('En panne')).toHaveAttribute('data-tone', 'danger')
    expect(within(row).getByText('PRS-02')).toBeInTheDocument()

    const tree = await screen.findByRole('tree', { name: 'Arborescence' })
    expect(within(tree).getByRole('treeitem', { name: /Ligne presses 1/ })).toHaveAttribute('aria-level', '3')
  })

  it('envoie les filtres à l’API, y compris la ligne choisie dans l’arbre', async () => {
    const fetchMock = mockApi()
    renderWithProviders(<EquipmentListPage />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })
    await screen.findByRole('link', { name: 'Presse Aida 250 t' })

    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Filtrer par statut' }), 'DOWN')
    await waitFor(() => expect(equipmentCalls(fetchMock).some((url) => url.includes('status=DOWN'))).toBe(true))

    await userEvent.click(await screen.findByRole('treeitem', { name: /Ligne presses 1/ }))
    await waitFor(() =>
      expect(equipmentCalls(fetchMock).some((url) => url.includes('areaId=l1') && url.includes('siteId=s1'))).toBe(true),
    )
  })

  it('imprime les étiquettes QR de la sélection', async () => {
    const fetchMock = mockApi()
    const tab = { opener: {}, location: { href: '' }, close: vi.fn() }
    vi.stubGlobal('open', vi.fn(() => tab))
    URL.createObjectURL = vi.fn(() => 'blob:labels')
    URL.revokeObjectURL = vi.fn()
    renderWithProviders(<EquipmentListPage />, { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS) })
    await screen.findByRole('link', { name: 'Presse Aida 250 t' })

    const printButton = screen.getByRole('button', { name: /Imprimer les étiquettes QR/ })
    expect(printButton).toBeDisabled()

    await userEvent.click(screen.getByRole('checkbox', { name: 'Sélectionner PRS-01 Presse Schuler 400 t' }))
    await userEvent.click(screen.getByRole('checkbox', { name: 'Sélectionner PRS-02 Presse Aida 250 t' }))
    expect(printButton).toHaveTextContent('(2)')
    await userEvent.click(printButton)
    await userEvent.click(await screen.findByRole('button', { name: 'Ouvrir le PDF' }))

    await waitFor(() => expect(tab.location.href).toBe('blob:labels'))
    const call = fetchMock.mock.calls.find(([url]) => String(url) === '/api/equipment/labels')!
    expect(JSON.parse(String(call[1]?.body))).toEqual({ ids: ['e1', 'e2'], startPosition: 1 })
  })

  it('masque la création, la sélection et l’impression au technicien (lecture seule)', async () => {
    mockApi()
    renderWithProviders(<EquipmentListPage />, { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS) })
    await screen.findByRole('link', { name: 'Presse Aida 250 t' })

    expect(screen.queryByRole('link', { name: /Nouvel équipement/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Imprimer les étiquettes QR/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument()
  })
})
