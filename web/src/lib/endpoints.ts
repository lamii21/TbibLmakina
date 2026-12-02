import { apiFetch, apiFetchBlob, type TokenResponse } from './http'
import type {
  Area,
  Criticality,
  DocumentType,
  Equipment,
  EquipmentDocument,
  EquipmentFamily,
  EquipmentHistory,
  EquipmentStatus,
  EquipmentTreeNode,
  Me,
  Meter,
  MeterKind,
  MeterReading,
  PageResponse,
  Role,
  RoleCode,
  Site,
  Supplier,
  User,
} from './types'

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

export const areasApi = {
  list: (siteId?: string) =>
    apiFetch<PageResponse<Area>>('/api/areas', { query: { siteId, size: 100, sort: 'code' } }),
}

export const suppliersApi = {
  list: () => apiFetch<PageResponse<Supplier>>('/api/suppliers', { query: { size: 100, sort: 'name' } }),
}

// --- Équipements (EF-01 à EF-07) ---

export interface EquipmentSearch {
  siteId?: string
  areaId?: string
  parentId?: string
  criticality?: Criticality | ''
  status?: EquipmentStatus | ''
  q?: string
  page: number
  size: number
  sort: string
}

export interface EquipmentPayload {
  id?: string
  areaId: string
  parentId: string | null
  code: string
  name: string
  family: EquipmentFamily
  brand: string | null
  model: string | null
  serialNumber: string | null
  commissioningDate: string | null
  criticality: Criticality
  status: EquipmentStatus
  productionValuePerHour: number | null
  supplierId: string | null
  warrantyEndDate: string | null
  version?: number
}

export const equipmentApi = {
  search: (params: EquipmentSearch) => apiFetch<PageResponse<Equipment>>('/api/equipment', { query: { ...params } }),
  tree: (siteId?: string) => apiFetch<EquipmentTreeNode[]>('/api/equipment/tree', { query: { siteId } }),
  get: (id: string) => apiFetch<Equipment>(`/api/equipment/${id}`),
  byQrToken: (token: string) => apiFetch<Equipment>(`/api/equipment/by-qr/${encodeURIComponent(token)}`),
  create: (payload: EquipmentPayload) => apiFetch<Equipment>('/api/equipment', { method: 'POST', json: payload }),
  update: (id: string, payload: EquipmentPayload) =>
    apiFetch<Equipment>(`/api/equipment/${id}`, { method: 'PUT', json: payload }),
  remove: (id: string) => apiFetch<void>(`/api/equipment/${id}`, { method: 'DELETE' }),
  qrCode: (id: string, size = 320) => apiFetchBlob(`/api/equipment/${id}/qr.png`, { query: { size } }),
  /** Planche A4 Avery L7160 (21 étiquettes) ; startPosition réutilise une planche entamée. */
  labels: (ids: string[], startPosition = 1) =>
    apiFetchBlob('/api/equipment/labels', { method: 'POST', json: { ids, startPosition } }),
  history: (id: string) => apiFetch<EquipmentHistory>(`/api/equipment/${id}/history`),
  documents: (id: string) => apiFetch<EquipmentDocument[]>(`/api/equipment/${id}/documents`),
  uploadDocument: (id: string, file: File, docType: DocumentType, title: string) => {
    const form = new FormData()
    form.append('file', file)
    form.append('docType', docType)
    if (title.trim()) form.append('title', title.trim())
    return apiFetch<EquipmentDocument>(`/api/equipment/${id}/documents`, { method: 'POST', form })
  },
  documentUrl: (id: string, documentId: string) =>
    apiFetch<{ url: string; expiresAt: string }>(`/api/equipment/${id}/documents/${documentId}/url`),
  removeDocument: (id: string, documentId: string) =>
    apiFetch<void>(`/api/equipment/${id}/documents/${documentId}`, { method: 'DELETE' }),
}

export interface MeterPayload {
  name: string
  kind: MeterKind
  unit: string
  version?: number
}

export const metersApi = {
  list: (equipmentId: string) => apiFetch<Meter[]>(`/api/equipment/${equipmentId}/meters`),
  create: (equipmentId: string, payload: MeterPayload) =>
    apiFetch<Meter>(`/api/equipment/${equipmentId}/meters`, { method: 'POST', json: payload }),
  remove: (id: string) => apiFetch<void>(`/api/meters/${id}`, { method: 'DELETE' }),
  readings: (id: string, page = 0, size = 10) =>
    apiFetch<PageResponse<MeterReading>>(`/api/meters/${id}/readings`, { query: { page, size, sort: 'readAt,desc' } }),
  addReading: (id: string, value: number, readAt?: string) =>
    apiFetch<MeterReading>(`/api/meters/${id}/readings`, { method: 'POST', json: { value, readAt } }),
  importCsv: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return apiFetch<{ imported: number; meters: number }>('/api/meters/readings/import', { method: 'POST', form })
  },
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
