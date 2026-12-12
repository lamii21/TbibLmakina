import { apiFetch, apiFetchBlob, type TokenResponse } from './http'
import type {
  Alert,
  AlertStatus,
  AlertSummary,
  AppNotification,
  Area,
  Attachment,
  AttachmentKind,
  Criticality,
  DocumentType,
  Equipment,
  EquipmentDocument,
  EquipmentFamily,
  EquipmentHistory,
  EquipmentStatus,
  EquipmentTreeNode,
  FailureCode,
  FailureCodeType,
  Forecast,
  IntervalUnit,
  Lockout,
  LockoutChecklistItem,
  Me,
  Meter,
  MeterKind,
  MeterReading,
  MeterSeries,
  MovementResult,
  PageResponse,
  Part,
  PartCategory,
  PartReservation,
  PartSupplier,
  PurchaseRequest,
  PurchaseRequestStatus,
  ReorderPoint,
  StockAlert,
  SyncConflict,
  SyncConflictResolution,
  SyncConflictStatus,
  StockMovement,
  StockValuation,
  WorkOrderParts,
  CompatibleEquipment,
  EquipmentPart,
  PlanDetail,
  PlanSummary,
  PlanWorkOrderRef,
  Priority,
  Role,
  RoleCode,
  Site,
  Supplier,
  TaskType,
  Technician,
  TriggerType,
  User,
  WorkOrderDetail,
  WorkOrderStatus,
  WorkOrderSummary,
  WorkOrderTask,
  WorkOrderType,
  Workload,
  WorkRequest,
  WorkRequestStatus,
} from './types'

export const authApi = {
  login: (email: string, password: string) =>
    apiFetch<TokenResponse>('/api/auth/login', { method: 'POST', json: { email, password } }),
  logout: () => apiFetch<void>('/api/auth/logout', { method: 'POST' }),
  me: () => apiFetch<Me>('/api/auth/me'),
  /** Portail opérateur : matricule + PIN (ADR 0008) ; session de 30 jours limitée à OPERATOR. */
  pinLogin: (employeeNumber: string, pin: string) =>
    apiFetch<TokenResponse>('/api/auth/pin-login', {
      method: 'POST',
      json: { employeeNumber, pin, deviceLabel: 'Portail web' },
    }),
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
  /** Matricule ; chaîne vide = retiré (le PIN est alors supprimé). */
  employeeNumber?: string | null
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
  setPin: (id: string, pin: string) => apiFetch<User>(`/api/admin/users/${id}/pin`, { method: 'PUT', json: { pin } }),
  clearPin: (id: string) => apiFetch<User>(`/api/admin/users/${id}/pin`, { method: 'DELETE' }),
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
    employeeNumber: user.employeeNumber ?? '',
    version: user.version,
    ...overrides,
  }
}

type SignedUrl = { url: string; expiresAt: string }

function uploadForm(file: Blob, fileName?: string) {
  const form = new FormData()
  form.append('file', file, fileName ?? (file instanceof File ? file.name : 'image.png'))
  return form
}

// --- Demandes d'intervention (EF-10 à EF-12) ---

export interface WorkRequestSearch {
  status?: WorkRequestStatus[]
  urgency?: Priority[]
  equipmentId?: string
  q?: string
  mine?: boolean
  page: number
  size: number
  sort: string
}

export interface WorkRequestCreatePayload {
  id?: string
  equipmentId?: string
  qrToken?: string
  description: string
  urgency: Priority
  equipmentStopped: boolean
  observedAt?: string
  source?: 'QR' | 'WEB'
}

export interface ConvertPayload {
  type: WorkOrderType
  priority?: Priority
  title?: string
  plannedStart?: string | null
  estimatedMinutes?: number | null
  technicianIds?: string[]
  leadTechnicianId?: string | null
  version: number
}

export const workRequestsApi = {
  search: (params: WorkRequestSearch) =>
    apiFetch<PageResponse<WorkRequest>>('/api/work-requests', {
      query: {
        status: params.status?.join(','),
        urgency: params.urgency?.join(','),
        equipmentId: params.equipmentId,
        q: params.q,
        mine: params.mine || undefined,
        page: params.page,
        size: params.size,
        sort: params.sort,
      },
    }),
  get: (id: string) => apiFetch<WorkRequest>(`/api/work-requests/${id}`),
  create: (payload: WorkRequestCreatePayload) =>
    apiFetch<WorkRequest>('/api/work-requests', { method: 'POST', json: payload }),
  addPhoto: (id: string, file: Blob) =>
    apiFetch<Attachment>(`/api/work-requests/${id}/photos`, { method: 'POST', form: uploadForm(file) }),
  photos: (id: string) => apiFetch<Attachment[]>(`/api/work-requests/${id}/photos`),
  photoUrl: (id: string, attachmentId: string) =>
    apiFetch<SignedUrl>(`/api/work-requests/${id}/photos/${attachmentId}/url`),
  accept: (id: string, version: number, comment?: string) =>
    apiFetch<WorkRequest>(`/api/work-requests/${id}/accept`, { method: 'POST', json: { comment, version } }),
  reject: (id: string, version: number, reason: string) =>
    apiFetch<WorkRequest>(`/api/work-requests/${id}/reject`, { method: 'POST', json: { reason, version } }),
  convert: (id: string, payload: ConvertPayload) =>
    apiFetch<WorkRequest>(`/api/work-requests/${id}/convert`, { method: 'POST', json: payload }),
}

// --- Ordres de travail (EF-12 à EF-17, EI-07) ---

export interface WorkOrderSearch {
  status?: WorkOrderStatus[]
  priority?: Priority[]
  type?: WorkOrderType[]
  technicianId?: string
  equipmentId?: string
  q?: string
  plannedFrom?: string
  plannedTo?: string
  unscheduled?: boolean
  page: number
  size: number
  sort: string
}

export interface WorkOrderCreatePayload {
  id?: string
  equipmentId: string
  type: WorkOrderType
  priority: Priority
  title: string
  description?: string | null
  plannedStart?: string | null
  estimatedMinutes?: number | null
  technicianIds?: string[]
  downtimeStart?: string | null
}

export interface TransitionPayload {
  to: WorkOrderStatus
  version: number
  comment?: string
  machineRestartedAt?: string
  machineStoppedAgain?: boolean
}

export interface ReportPayload {
  symptomCodeId: string | null
  causeCodeId: string | null
  remedyCodeId: string | null
  actionReport: string | null
  version: number
}

export const workOrdersApi = {
  search: (params: WorkOrderSearch) =>
    apiFetch<PageResponse<WorkOrderSummary>>('/api/work-orders', {
      query: {
        status: params.status?.join(','),
        priority: params.priority?.join(','),
        type: params.type?.join(','),
        technicianId: params.technicianId,
        equipmentId: params.equipmentId,
        q: params.q,
        plannedFrom: params.plannedFrom,
        plannedTo: params.plannedTo,
        unscheduled: params.unscheduled || undefined,
        page: params.page,
        size: params.size,
        sort: params.sort,
      },
    }),
  get: (id: string) => apiFetch<WorkOrderDetail>(`/api/work-orders/${id}`),
  create: (payload: WorkOrderCreatePayload) =>
    apiFetch<WorkOrderDetail>('/api/work-orders', { method: 'POST', json: payload }),
  transition: (id: string, payload: TransitionPayload) =>
    apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/transitions`, { method: 'POST', json: payload }),
  assign: (id: string, technicianIds: string[], leadTechnicianId: string | null, version: number) =>
    apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/assignments`, {
      method: 'PUT',
      json: { technicianIds, leadTechnicianId, version },
    }),
  schedule: (id: string, plannedStart: string, technicianIds: string[] | undefined, version: number) =>
    apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/schedule`, {
      method: 'PUT',
      json: { plannedStart, technicianIds, version },
    }),
  workload: (from: string, to: string) => apiFetch<Workload>('/api/work-orders/workload', { query: { from, to } }),
  report: (id: string, payload: ReportPayload) =>
    apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/report`, { method: 'PUT', json: payload }),
  startLabor: (id: string) => apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/labor/start`, { method: 'POST', json: {} }),
  stopLabor: (id: string) => apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/labor/stop`, { method: 'POST' }),
  addLabor: (id: string, startedAt: string, finishedAt: string, notes?: string) =>
    apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/labor`, {
      method: 'POST',
      json: { startedAt, finishedAt, notes: notes || undefined },
    }),
  upload: (id: string, file: Blob, kind: AttachmentKind, fileName?: string) =>
    apiFetch<Attachment>(`/api/work-orders/${id}/attachments`, {
      method: 'POST',
      form: uploadForm(file, fileName),
      query: { kind },
    }),
  attachmentUrl: (id: string, attachmentId: string) =>
    apiFetch<SignedUrl>(`/api/work-orders/${id}/attachments/${attachmentId}/url`),
  checkLockoutStep: (id: string, stepId: string, checked: boolean) =>
    apiFetch<Lockout>(`/api/work-orders/${id}/lockout/steps/${stepId}`, { method: 'PUT', json: { checked } }),
  completeLockout: (id: string) => apiFetch<Lockout>(`/api/work-orders/${id}/lockout/complete`, { method: 'POST' }),
  downtime: (id: string, downtimeStart: string | null, downtimeEnd: string | null, version: number) =>
    apiFetch<WorkOrderDetail>(`/api/work-orders/${id}/downtime`, {
      method: 'PUT',
      json: { downtimeStart, downtimeEnd, version },
    }),
}

export const techniciansApi = {
  list: () => apiFetch<Technician[]>('/api/technicians'),
}

// --- Notifications (cloche de l'en-tête) ---

export const notificationsApi = {
  list: (unreadOnly = false, size = 10) =>
    apiFetch<PageResponse<AppNotification>>('/api/notifications', {
      query: { unreadOnly: unreadOnly || undefined, size, sort: 'createdAt,desc' },
    }),
  unreadCount: () => apiFetch<{ count: number }>('/api/notifications/unread-count'),
  markRead: (id: string) => apiFetch<AppNotification>(`/api/notifications/${id}/read`, { method: 'POST' }),
  markAllRead: () => apiFetch<{ updated: number }>('/api/notifications/read-all', { method: 'POST' }),
}

// --- Référentiels du module (codes de panne, check-list de consignation) ---

export interface FailureCodePayload {
  id?: string
  type: FailureCodeType
  code: string
  labelFr: string
  labelAr: string | null
  equipmentFamily: EquipmentFamily | null
  version?: number
}

export const failureCodesApi = {
  list: (type?: FailureCodeType, family?: EquipmentFamily) =>
    apiFetch<FailureCode[]>('/api/failure-codes', { query: { type, family } }),
  create: (payload: FailureCodePayload) => apiFetch<FailureCode>('/api/failure-codes', { method: 'POST', json: payload }),
  update: (id: string, payload: FailureCodePayload) =>
    apiFetch<FailureCode>(`/api/failure-codes/${id}`, { method: 'PUT', json: payload }),
  remove: (id: string) => apiFetch<void>(`/api/failure-codes/${id}`, { method: 'DELETE' }),
}

export interface LockoutItemPayload {
  id?: string
  labelFr: string
  labelAr: string | null
  equipmentFamily: EquipmentFamily | null
  active: boolean
}

export const lockoutChecklistApi = {
  list: () => apiFetch<LockoutChecklistItem[]>('/api/admin/lockout-checklist'),
  replace: (items: LockoutItemPayload[]) =>
    apiFetch<LockoutChecklistItem[]>('/api/admin/lockout-checklist', { method: 'PUT', json: { items } }),
}

// --- Compteurs : télémétrie et courbe (ADR 0011, 0012) ---

export interface MeterTelemetryPayload {
  telemetryKey: string | null
  alertLow: number | null
  alertHigh: number | null
  version: number
}

export const meterTelemetryApi = {
  update: (id: string, payload: MeterTelemetryPayload) =>
    apiFetch<Meter>(`/api/meters/${id}/telemetry`, { method: 'PUT', json: payload }),
  series: (id: string, from: string, to: string, bucketMinutes?: number) =>
    apiFetch<MeterSeries>(`/api/meters/${id}/readings/series`, { query: { from, to, bucketMinutes } }),
}

// --- Préventif (EF-20 à EF-24) ---

export interface PlanSearch {
  equipmentId?: string
  triggerType?: TriggerType | ''
  active?: boolean | null
  overdue?: boolean | null
  q?: string
  page: number
  size: number
  sort: string
}

export interface PlanTaskPayload {
  id?: string
  type: TaskType
  label: string
  unit?: string | null
  minValue?: number | null
  maxValue?: number | null
}

export interface PlanPayload {
  id?: string
  equipmentId: string
  name: string
  description?: string | null
  triggerType: TriggerType
  intervalValue?: number | null
  intervalUnit?: IntervalUnit | null
  meterId?: string | null
  meterInterval?: number | null
  leadTimeDays: number
  priority: Priority
  estimatedMinutes?: number | null
  requiredSkills: string[]
  defaultTechnicianId?: string | null
  startDate?: string | null
  meterStartValue?: number | null
  active: boolean
  tasks: PlanTaskPayload[]
  version?: number
}

export const preventiveApi = {
  search: (params: PlanSearch) =>
    apiFetch<PageResponse<PlanSummary>>('/api/preventive-plans', {
      query: {
        equipmentId: params.equipmentId,
        triggerType: params.triggerType || undefined,
        active: params.active ?? undefined,
        overdue: params.overdue ?? undefined,
        q: params.q,
        page: params.page,
        size: params.size,
        sort: params.sort,
      },
    }),
  forEquipment: (equipmentId: string) => apiFetch<PlanSummary[]>(`/api/equipment/${equipmentId}/preventive-plans`),
  get: (id: string) => apiFetch<PlanDetail>(`/api/preventive-plans/${id}`),
  workOrders: (id: string) => apiFetch<PlanWorkOrderRef[]>(`/api/preventive-plans/${id}/work-orders`),
  create: (payload: PlanPayload) => apiFetch<PlanDetail>('/api/preventive-plans', { method: 'POST', json: payload }),
  update: (id: string, payload: PlanPayload) =>
    apiFetch<PlanDetail>(`/api/preventive-plans/${id}`, { method: 'PUT', json: payload }),
  remove: (id: string) => apiFetch<void>(`/api/preventive-plans/${id}`, { method: 'DELETE' }),
  generate: (id: string) =>
    apiFetch<{ created: boolean; workOrder: PlanWorkOrderRef }>(`/api/preventive-plans/${id}/generate`, {
      method: 'POST',
    }),
  forecast: (from: string, to: string, siteId?: string) =>
    apiFetch<Forecast>('/api/preventive/forecast', { query: { from, to, siteId } }),
}

// --- Gamme opératoire d'un OT (EF-23) ---

export interface TaskUpdatePayload {
  checked?: boolean | null
  measuredValue?: number | null
  comment?: string | null
  version: number
}

export interface SignalWorkRequestPayload {
  id?: string
  description?: string | null
  urgency: Priority
  equipmentStopped: boolean
  source?: 'WEB' | 'MOBILE'
}

export const workOrderTasksApi = {
  list: (workOrderId: string) => apiFetch<WorkOrderTask[]>(`/api/work-orders/${workOrderId}/tasks`),
  update: (workOrderId: string, taskId: string, payload: TaskUpdatePayload) =>
    apiFetch<WorkOrderTask>(`/api/work-orders/${workOrderId}/tasks/${taskId}`, { method: 'PUT', json: payload }),
  photo: (workOrderId: string, taskId: string, file: Blob) =>
    apiFetch<WorkOrderTask>(`/api/work-orders/${workOrderId}/tasks/${taskId}/photo`, {
      method: 'POST',
      form: uploadForm(file),
    }),
  workRequest: (workOrderId: string, taskId: string, payload: SignalWorkRequestPayload) =>
    apiFetch<WorkRequest>(`/api/work-orders/${workOrderId}/tasks/${taskId}/work-request`, {
      method: 'POST',
      json: { ...payload, source: 'WEB' },
    }),
}

// --- Alertes de seuil (EI-15, ADR 0011) ---

export interface AlertSearch {
  status?: AlertStatus[]
  equipmentId?: string
  siteId?: string
  page: number
  size: number
  sort: string
}

export const alertsApi = {
  search: (params: AlertSearch) =>
    apiFetch<PageResponse<Alert>>('/api/alerts', {
      query: {
        status: params.status?.join(','),
        equipmentId: params.equipmentId,
        siteId: params.siteId,
        page: params.page,
        size: params.size,
        sort: params.sort,
      },
    }),
  summary: () => apiFetch<AlertSummary>('/api/alerts/summary'),
  get: (id: string) => apiFetch<Alert>(`/api/alerts/${id}`),
  acknowledge: (id: string) => apiFetch<Alert>(`/api/alerts/${id}/acknowledge`, { method: 'POST' }),
  workRequest: (id: string, payload: Omit<SignalWorkRequestPayload, 'source'>) =>
    apiFetch<WorkRequest>(`/api/alerts/${id}/work-request`, { method: 'POST', json: payload }),
}

// --- Stock (EF-30 à EF-34, EI-14, ADR 0013) ---

export interface PartSearch {
  q?: string
  category?: PartCategory | ''
  warehouse?: string
  belowMinimum?: boolean | null
  criticality?: Criticality | ''
  equipmentId?: string
  page: number
  size: number
  sort: string
}

export interface PartPayload {
  id?: string
  reference: string
  name: string
  description: string | null
  category: PartCategory
  unit: string
  warehouse: string | null
  aisle: string | null
  bin: string | null
  minStock: number
  safetyStock: number
  reorderQuantity: number | null
  criticality: Criticality
  preferredSupplierId: string | null
  version?: number
}

/** Saisie idempotente : l'id client (UUID v7) évite un doublon si la requête est renvoyée. */
export interface ReceiptPayload {
  id?: string
  partId: string
  quantity: number
  unitCost: number
  reason?: string | null
}

export interface AdjustmentPayload {
  id?: string
  partId: string
  countedQuantity: number
  reason: string
}

export interface WorkOrderMovementPayload {
  id?: string
  partId: string
  quantity: number
  reason?: string | null
}

export const partsApi = {
  search: (params: PartSearch) =>
    apiFetch<PageResponse<Part>>('/api/parts', {
      query: {
        q: params.q || undefined,
        category: params.category || undefined,
        warehouse: params.warehouse || undefined,
        belowMinimum: params.belowMinimum ?? undefined,
        criticality: params.criticality || undefined,
        equipmentId: params.equipmentId,
        page: params.page,
        size: params.size,
        sort: params.sort,
      },
    }),
  warehouses: () => apiFetch<string[]>('/api/parts/warehouses'),
  byReference: (reference: string) => apiFetch<Part>(`/api/parts/by-reference/${encodeURIComponent(reference)}`),
  get: (id: string) => apiFetch<Part>(`/api/parts/${id}`),
  create: (payload: PartPayload) => apiFetch<Part>('/api/parts', { method: 'POST', json: payload }),
  update: (id: string, payload: PartPayload) => apiFetch<Part>(`/api/parts/${id}`, { method: 'PUT', json: payload }),
  remove: (id: string) => apiFetch<void>(`/api/parts/${id}`, { method: 'DELETE' }),
  suppliers: (id: string) => apiFetch<PartSupplier[]>(`/api/parts/${id}/suppliers`),
  equipment: (id: string) => apiFetch<CompatibleEquipment[]>(`/api/parts/${id}/equipment`),
  reservations: (id: string) => apiFetch<PartReservation[]>(`/api/parts/${id}/reservations`),
  movements: (id: string, page = 0, size = 20) =>
    apiFetch<PageResponse<StockMovement>>(`/api/parts/${id}/movements`, {
      query: { page, size, sort: 'occurredAt,desc' },
    }),
  reorderPoint: (id: string) => apiFetch<ReorderPoint>(`/api/parts/${id}/reorder-point`),
  photoUrl: (id: string) => apiFetch<SignedUrl>(`/api/parts/${id}/photo`),
  uploadPhoto: (id: string, file: File) => apiFetch<Part>(`/api/parts/${id}/photo`, { method: 'POST', form: uploadForm(file) }),
  forEquipment: (equipmentId: string) => apiFetch<EquipmentPart[]>(`/api/equipment/${equipmentId}/parts`),
}

export const stockApi = {
  receipt: (payload: ReceiptPayload) => apiFetch<MovementResult>('/api/stock/receipts', { method: 'POST', json: payload }),
  adjustment: (payload: AdjustmentPayload) =>
    apiFetch<MovementResult>('/api/stock/adjustments', { method: 'POST', json: payload }),
  alerts: () => apiFetch<StockAlert[]>('/api/stock/alerts'),
  valuation: () => apiFetch<StockValuation>('/api/stock/valuation'),
}

export interface PurchaseRequestSearch {
  status?: PurchaseRequestStatus | ''
  partId?: string
  page: number
  size: number
  sort: string
}

export interface PurchaseRequestPayload {
  id?: string
  partId: string
  supplierId: string | null
  quantity: number
  unitPrice: number | null
  notes: string | null
}

export const purchaseRequestsApi = {
  search: (params: PurchaseRequestSearch) =>
    apiFetch<PageResponse<PurchaseRequest>>('/api/purchase-requests', {
      query: {
        status: params.status || undefined,
        partId: params.partId,
        page: params.page,
        size: params.size,
        sort: params.sort,
      },
    }),
  get: (id: string) => apiFetch<PurchaseRequest>(`/api/purchase-requests/${id}`),
  create: (payload: PurchaseRequestPayload) =>
    apiFetch<PurchaseRequest>('/api/purchase-requests', { method: 'POST', json: payload }),
  update: (id: string, payload: Omit<PurchaseRequestPayload, 'id' | 'partId'> & { version: number }) =>
    apiFetch<PurchaseRequest>(`/api/purchase-requests/${id}`, { method: 'PUT', json: payload }),
  send: (id: string, version: number) =>
    apiFetch<PurchaseRequest>(`/api/purchase-requests/${id}/send`, { method: 'POST', json: { version } }),
  receive: (id: string, payload: { movementId?: string; quantity: number; unitCost: number; version: number }) =>
    apiFetch<PurchaseRequest>(`/api/purchase-requests/${id}/receive`, { method: 'POST', json: payload }),
  cancel: (id: string, version: number) =>
    apiFetch<PurchaseRequest>(`/api/purchase-requests/${id}/cancel`, { method: 'POST', json: { version } }),
}

export const workOrderPartsApi = {
  list: (workOrderId: string) => apiFetch<WorkOrderParts>(`/api/work-orders/${workOrderId}/parts`),
  reserve: (workOrderId: string, partId: string, quantity: number) =>
    apiFetch<WorkOrderParts>(`/api/work-orders/${workOrderId}/parts/${partId}/reservation`, {
      method: 'PUT',
      json: { quantity },
    }),
  transfer: (workOrderId: string, partId: string, fromWorkOrderId: string, quantity: number, reason: string) =>
    apiFetch<WorkOrderParts>(`/api/work-orders/${workOrderId}/parts/${partId}/reservation/transfer`, {
      method: 'POST',
      json: { fromWorkOrderId, quantity, reason },
    }),
  issue: (workOrderId: string, payload: WorkOrderMovementPayload) =>
    apiFetch<MovementResult>(`/api/work-orders/${workOrderId}/parts/issues`, { method: 'POST', json: payload }),
  giveBack: (workOrderId: string, payload: WorkOrderMovementPayload) =>
    apiFetch<MovementResult>(`/api/work-orders/${workOrderId}/parts/returns`, { method: 'POST', json: payload }),
}

// --- Conflits de synchronisation (phase 7, ADR 0015) ---

export interface SyncConflictSearch {
  status?: SyncConflictStatus
  workOrderId?: string
  page?: number
  size?: number
}

export const syncConflictsApi = {
  search: (params: SyncConflictSearch) =>
    apiFetch<PageResponse<SyncConflict>>('/api/sync-conflicts', { query: { ...params } }),
  /** Nombre de conflits ouverts du site (pastille, bandeau de l'OT). */
  openCount: (workOrderId?: string) =>
    apiFetch<PageResponse<SyncConflict>>('/api/sync-conflicts', {
      query: { status: 'OPEN', workOrderId, size: 1 },
    }).then((page) => page.totalElements),
  get: (id: string) => apiFetch<SyncConflict>(`/api/sync-conflicts/${id}`),
  resolve: (id: string, payload: { resolution: SyncConflictResolution; comment: string | null; version: number }) =>
    apiFetch<SyncConflict>(`/api/sync-conflicts/${id}/resolve`, { method: 'POST', json: payload }),
}
