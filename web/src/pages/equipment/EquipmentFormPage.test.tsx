import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { MANAGER_PERMISSIONS, fakeUser, jsonResponse, renderWithProviders } from '@/test/utils'
import { EquipmentFormPage } from './EquipmentFormPage'
import { equipmentSchema, toPayload, type EquipmentFormValues } from './equipmentForm'

const PAGE = { page: 0, size: 100, totalElements: 1, totalPages: 1, sort: [] }

function mockApi(onPost: (body: unknown) => Response = () => jsonResponse({ id: 'new-id', code: 'PRS-09' }, 201)) {
  const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
    const url = String(input)
    if (url.startsWith('/api/equipment') && init?.method === 'POST') {
      return Promise.resolve(onPost(JSON.parse(String(init.body))))
    }
    if (url.startsWith('/api/sites')) {
      return Promise.resolve(jsonResponse({ ...PAGE, content: [{ id: 's1', code: 'CAS', name: 'Casablanca' }] }))
    }
    if (url.startsWith('/api/areas')) {
      return Promise.resolve(jsonResponse({
        ...PAGE,
        content: [{ id: 'l1', code: 'L1', name: 'Ligne 1', type: 'LINE', site: { id: 's1' }, parent: { id: 'w1', code: 'EMB', name: 'Emboutissage' } }],
      }))
    }
    if (url.startsWith('/api/suppliers')) return Promise.resolve(jsonResponse({ ...PAGE, content: [] }))
    if (url.startsWith('/api/equipment')) return Promise.resolve(jsonResponse({ ...PAGE, content: [] }))
    return Promise.resolve(jsonResponse({}, 404))
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

function renderForm() {
  return renderWithProviders(
    <Routes>
      <Route path="/equipment/new" element={<EquipmentFormPage />} />
      <Route path="/equipment/:id" element={<p>Fiche ouverte</p>} />
    </Routes>,
    { user: fakeUser(['MAINTENANCE_MANAGER'], MANAGER_PERMISSIONS), route: '/equipment/new' },
  )
}

async function fillRequired() {
  await userEvent.type(screen.getByLabelText(/^Code/), 'prs-09')
  await userEvent.type(screen.getByLabelText(/^Désignation/), 'Presse Schuler 400 t')
  await userEvent.selectOptions(await screen.findByLabelText(/^Site/), 's1')
  await screen.findByRole('option', { name: 'Emboutissage › Ligne 1' })
  await userEvent.selectOptions(screen.getByLabelText(/^Atelier \/ ligne/), 'l1')
}

describe('EquipmentFormPage', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('signale les champs obligatoires sans appeler l’API', async () => {
    const fetchMock = mockApi()
    renderForm()

    await userEvent.click(screen.getByRole('button', { name: 'Enregistrer' }))

    expect(await screen.findAllByText('Champ obligatoire')).toHaveLength(4) // code, désignation, site, ligne
    expect(screen.getByLabelText(/^Code/)).toHaveAttribute('aria-invalid', 'true')
    expect(fetchMock.mock.calls.some(([, init]) => init?.method === 'POST')).toBe(false)
  })

  it('refuse un code invalide et une garantie antérieure à la mise en service', async () => {
    mockApi()
    renderForm()

    await userEvent.type(screen.getByLabelText(/^Code/), 'PRS 01!')
    await userEvent.type(screen.getByLabelText('Mise en service'), '2024-06-01')
    await userEvent.type(screen.getByLabelText('Fin de garantie'), '2023-01-01')
    await userEvent.click(screen.getByRole('button', { name: 'Enregistrer' }))

    expect(await screen.findByText('Lettres, chiffres, tiret, point ou soulignement uniquement')).toBeInTheDocument()
    expect(screen.getByText('La fin de garantie précède la mise en service')).toBeInTheDocument()
  })

  it('crée l’équipement puis ouvre sa fiche', async () => {
    let posted: unknown
    mockApi((body) => {
      posted = body
      return jsonResponse({ id: 'new-id', code: 'PRS-09' }, 201)
    })
    renderForm()

    await fillRequired()
    await userEvent.type(screen.getByLabelText(/^Valeur de production/), '3500,50')
    await userEvent.click(screen.getByRole('button', { name: 'Enregistrer' }))

    expect(await screen.findByText('Fiche ouverte')).toBeInTheDocument()
    expect(posted).toMatchObject({
      code: 'prs-09', name: 'Presse Schuler 400 t', areaId: 'l1', parentId: null, family: 'PRESS',
      criticality: 'B', status: 'RUNNING', productionValuePerHour: 3500.5, brand: null,
    })
  })

  it('affiche sous le champ un code déjà utilisé', async () => {
    mockApi(() => jsonResponse({ code: 'CODE_ALREADY_USED', detail: 'used' }, 409))
    renderForm()

    await fillRequired()
    await userEvent.click(screen.getByRole('button', { name: 'Enregistrer' }))

    await waitFor(() => expect(screen.getByLabelText(/^Code/)).toHaveAccessibleDescription(/Ce code est déjà utilisé/))
  })
})

describe('equipmentForm', () => {
  const base: EquipmentFormValues = {
    code: ' PRS-01 ', name: 'Presse', family: 'PRESS', siteId: 's1', areaId: 'l1', parentId: '', brand: '  ',
    model: 'M', serialNumber: '', commissioningDate: '2020-01-15', criticality: 'A', status: 'DOWN',
    productionValuePerHour: '', supplierId: '', warrantyEndDate: '',
  }

  it('convertit les champs vides en null et garde la version pour une modification', () => {
    expect(toPayload(base, 4)).toMatchObject({
      code: 'PRS-01', brand: null, model: 'M', parentId: null, supplierId: null, productionValuePerHour: null,
      commissioningDate: '2020-01-15', warrantyEndDate: null, version: 4,
    })
  })

  it('accepte la virgule décimale et refuse plus de 2 décimales', () => {
    expect(equipmentSchema.safeParse({ ...base, productionValuePerHour: '1200,75' }).success).toBe(true)
    expect(equipmentSchema.safeParse({ ...base, productionValuePerHour: '12.345' }).success).toBe(false)
    expect(equipmentSchema.safeParse({ ...base, productionValuePerHour: '-5' }).success).toBe(false)
  })
})
