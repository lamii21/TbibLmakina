import type { ReactElement } from 'react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { vi } from 'vitest'
import { AuthContext, type AuthContextValue } from '@/auth/context'
import type { Me, Permission, RoleCode } from '@/lib/types'

export function fakeUser(roles: RoleCode[], permissions: Permission[]): Me {
  return {
    id: '01936a00-0000-7000-8000-000000000123',
    email: 'test@atlas-demo.test',
    firstName: 'Hamza',
    lastName: 'Ouazzani',
    preferredLanguage: 'fr',
    site: null,
    roles,
    permissions,
    authMethod: 'PASSWORD',
    employeeNumber: null,
  }
}

export const ADMIN_PERMISSIONS: Permission[] = [
  'EQUIPMENT_READ', 'EQUIPMENT_WRITE', 'METER_READING_CREATE', 'WORK_REQUEST_READ_ALL', 'WORK_ORDER_READ_ALL', 'PREVENTIVE_READ',
  'STOCK_READ', 'KPI_READ_ALL', 'USER_MANAGE', 'REFERENTIAL_MANAGE',
]

export const MANAGER_PERMISSIONS: Permission[] = [
  'EQUIPMENT_READ', 'EQUIPMENT_WRITE', 'METER_READING_CREATE', 'WORK_REQUEST_READ_ALL', 'WORK_REQUEST_UPDATE',
  'WORK_REQUEST_VALIDATE', 'WORK_ORDER_CREATE', 'WORK_ORDER_READ_ALL', 'WORK_ORDER_UPDATE_ALL', 'WORK_ORDER_VALIDATE',
  'PREVENTIVE_READ', 'PREVENTIVE_WRITE', 'STOCK_READ', 'KPI_READ_ALL',
]

export const TECHNICIAN_PERMISSIONS: Permission[] = [
  'EQUIPMENT_READ', 'METER_READING_CREATE', 'WORK_REQUEST_CREATE', 'WORK_REQUEST_READ_ALL', 'WORK_ORDER_READ_ASSIGNED',
  'WORK_ORDER_UPDATE_ASSIGNED', 'PREVENTIVE_READ', 'STOCK_READ', 'STOCK_ISSUE', 'KPI_READ_OWN',
]

export const STOREKEEPER_PERMISSIONS: Permission[] = [
  'EQUIPMENT_READ', 'WORK_ORDER_READ_ALL', 'STOCK_READ', 'STOCK_WRITE', 'STOCK_VALIDATE', 'STOCK_ISSUE', 'KPI_READ_STOCK',
]

export const OPERATOR_PERMISSIONS: Permission[] = ['EQUIPMENT_READ', 'WORK_REQUEST_CREATE', 'WORK_REQUEST_READ_OWN']

/** Rendu avec routeur, React Query et un contexte d'authentification simulé. */
export function renderWithProviders(
  ui: ReactElement,
  { user = null, route = '/', auth = {} }: { user?: Me | null; route?: string; auth?: Partial<AuthContextValue> } = {},
) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } })
  const value: AuthContextValue = {
    status: user ? 'authenticated' : 'anonymous',
    user,
    login: vi.fn().mockResolvedValue(undefined),
    pinLogin: vi.fn().mockResolvedValue(undefined),
    logout: vi.fn().mockResolvedValue(undefined),
    hasPermission: (...permissions) => !!user && permissions.some((p) => user.permissions.includes(p)),
    ...auth,
  }
  return {
    auth: value,
    ...render(
      <QueryClientProvider client={queryClient}>
        <AuthContext.Provider value={value}>
          <MemoryRouter initialEntries={[route]}>{ui}</MemoryRouter>
        </AuthContext.Provider>
      </QueryClientProvider>,
    ),
  }
}

export function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}
