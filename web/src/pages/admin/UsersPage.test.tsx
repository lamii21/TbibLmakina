import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { Route, Routes } from 'react-router-dom'
import { RequirePermission } from '@/auth/guards'
import i18n from '@/i18n'
import type { PageResponse, Role, User } from '@/lib/types'
import {
  ADMIN_PERMISSIONS,
  TECHNICIAN_PERMISSIONS,
  fakeUser,
  jsonResponse,
  renderWithProviders,
} from '@/test/utils'
import { UsersPage } from './UsersPage'

const USERS: PageResponse<User> = {
  content: [
    {
      id: 'u1', email: 'khadija.benjelloun@atlas-demo.test', firstName: 'Khadija', lastName: 'Benjelloun',
      phone: null, preferredLanguage: 'fr', site: { id: 's1', code: 'CAS', name: 'Usine de Casablanca' },
      hourlyRate: 180, active: true, locked: false, lockedUntil: null, lastLoginAt: null,
      roles: ['MAINTENANCE_MANAGER'], employeeNumber: null, hasPin: false, pinLocked: false, pinUpdatedAt: null, createdAt: '2026-11-29T10:00:00Z', updatedAt: '2026-11-29T10:00:00Z', version: 0,
    },
    {
      id: 'u2', email: 'omar.bennani@atlas-demo.test', firstName: 'Omar', lastName: 'Bennani',
      phone: null, preferredLanguage: 'ar', site: null, hourlyRate: null, active: false, locked: false,
      lockedUntil: null, lastLoginAt: null, roles: ['OPERATOR'],
      employeeNumber: 'OP-0001', hasPin: true, pinLocked: false, pinUpdatedAt: '2026-11-29T10:00:00Z',
      createdAt: '2026-11-29T10:00:00Z', updatedAt: '2026-11-29T10:00:00Z', version: 3,
    },
  ],
  page: 0, size: 20, totalElements: 2, totalPages: 1, sort: ['lastName,asc'],
}

const ROLES: Role[] = (['ADMIN', 'MAINTENANCE_MANAGER', 'TECHNICIAN', 'OPERATOR', 'STOREKEEPER', 'MANAGEMENT'] as const)
  .map((code) => ({ code, labelFr: code, labelAr: code, permissions: [] }))

function mockApi() {
  const fetchMock = vi.fn((input: RequestInfo | URL, _init?: RequestInit) => {
    void _init
    const url = String(input)
    if (url.startsWith('/api/admin/users')) return Promise.resolve(jsonResponse(USERS))
    if (url.startsWith('/api/admin/roles')) return Promise.resolve(jsonResponse(ROLES))
    if (url.startsWith('/api/sites')) return Promise.resolve(jsonResponse({ ...USERS, content: [] }))
    return Promise.resolve(jsonResponse({}, 404))
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('UsersPage', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('liste les utilisateurs avec rôles et statut', async () => {
    mockApi()
    renderWithProviders(<UsersPage />, { user: fakeUser(['ADMIN'], ADMIN_PERMISSIONS) })

    const row = (await screen.findByText('Khadija Benjelloun')).closest('tr')!
    expect(within(row).getByText('Responsable maintenance')).toBeInTheDocument()
    expect(within(row).getByText('Actif')).toBeInTheDocument()
    expect(within(row).getByText('Usine de Casablanca')).toBeInTheDocument()

    const inactiveRow = screen.getByText('Omar Bennani').closest('tr')!
    expect(within(inactiveRow).getByText('Inactif')).toBeInTheDocument()
  })

  it('envoie le tri demandé à l’API', async () => {
    const fetchMock = mockApi()
    renderWithProviders(<UsersPage />, { user: fakeUser(['ADMIN'], ADMIN_PERMISSIONS) })
    await screen.findByText('Khadija Benjelloun')

    await userEvent.click(screen.getByRole('button', { name: /E-mail/ }))

    await waitFor(() =>
      expect(fetchMock.mock.calls.some(([url]) => String(url).includes('sort=email%2Casc'))).toBe(true),
    )
  })

  it('désactive un compte avec la version courante (verrouillage optimiste)', async () => {
    const fetchMock = mockApi()
    renderWithProviders(<UsersPage />, { user: fakeUser(['ADMIN'], ADMIN_PERMISSIONS) })
    const row = (await screen.findByText('Khadija Benjelloun')).closest('tr')!

    await userEvent.click(within(row).getByRole('button', { name: 'Désactiver' }))

    await waitFor(() => {
      const put = fetchMock.mock.calls.find(([, init]) => init?.method === 'PUT')
      expect(put).toBeDefined()
      const body = JSON.parse(String(put![1]?.body))
      expect(body).toMatchObject({ active: false, version: 0, roles: ['MAINTENANCE_MANAGER'] })
    })
  })

  it("refuse l'accès à la page sans la permission USER_MANAGE", () => {
    mockApi()
    renderWithProviders(
      <Routes>
        <Route
          path="/admin/users"
          element={
            <RequirePermission permission="USER_MANAGE">
              <UsersPage />
            </RequirePermission>
          }
        />
      </Routes>,
      { user: fakeUser(['TECHNICIAN'], TECHNICIAN_PERMISSIONS), route: '/admin/users' },
    )

    expect(screen.getByText('Accès refusé')).toBeInTheDocument()
    expect(screen.queryByText('Utilisateurs')).not.toBeInTheDocument()
  })
})
