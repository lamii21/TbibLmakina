import { apiFetch, type TokenResponse } from './http'
import type { Me, PageResponse, Role, RoleCode, Site, User } from './types'

export const authApi = {
  login: (email: string, password: string) =>
    apiFetch<TokenResponse>('/api/auth/login', { method: 'POST', json: { email, password } }),
  logout: () => apiFetch<void>('/api/auth/logout', { method: 'POST' }),
  me: () => apiFetch<Me>('/api/auth/me'),
}

export interface UserSearch {
  q?: string
  role?: RoleCode | ''
  active?: boolean | null
  page: number
  size: number
  sort: string
}

export interface UserPayload {
  email: string
  firstName: string
  lastName: string
  phone?: string | null
  preferredLanguage: 'fr' | 'ar' | 'en'
  siteId?: string | null
  roles: RoleCode[]
  active: boolean
  password?: string
  newPassword?: string
  version?: number
}

export const usersApi = {
  search: (params: UserSearch) =>
    apiFetch<PageResponse<User>>('/api/admin/users', {
      query: { q: params.q, role: params.role, active: params.active, page: params.page, size: params.size, sort: params.sort },
    }),
  create: (payload: UserPayload) => apiFetch<User>('/api/admin/users', { method: 'POST', json: payload }),
  update: (id: string, payload: UserPayload) =>
    apiFetch<User>(`/api/admin/users/${id}`, { method: 'PUT', json: payload }),
  remove: (id: string) => apiFetch<void>(`/api/admin/users/${id}`, { method: 'DELETE' }),
  revokeSessions: (id: string) =>
    apiFetch<{ revoked: number }>(`/api/admin/users/${id}/revoke-sessions`, { method: 'POST' }),
  unlock: (id: string) => apiFetch<User>(`/api/admin/users/${id}/unlock`, { method: 'POST' }),
  roles: () => apiFetch<Role[]>('/api/admin/roles'),
}

export const sitesApi = {
  list: () => apiFetch<PageResponse<Site>>('/api/sites', { query: { size: 100, sort: 'name' } }),
}

/** Corps de mise à jour complet à partir d'un utilisateur existant (verrouillage optimiste). */
export function toUpdatePayload(user: User, overrides: Partial<UserPayload> = {}): UserPayload {
  return {
    email: user.email,
    firstName: user.firstName,
    lastName: user.lastName,
    phone: user.phone,
    preferredLanguage: user.preferredLanguage,
    siteId: user.site?.id ?? null,
    roles: user.roles,
    active: user.active,
    version: user.version,
    ...overrides,
  }
}
