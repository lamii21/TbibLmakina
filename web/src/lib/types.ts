export type RoleCode = 'ADMIN' | 'MAINTENANCE_MANAGER' | 'TECHNICIAN' | 'OPERATOR' | 'STOREKEEPER' | 'MANAGEMENT'

/** Permissions renvoyées par /api/auth/me (miroir de Permission.java, matrice §3.1). */
export type Permission =
  | 'EQUIPMENT_READ'
  | 'EQUIPMENT_WRITE'
  | 'METER_READING_CREATE'
  | 'WORK_REQUEST_CREATE'
  | 'WORK_REQUEST_READ_ALL'
  | 'WORK_REQUEST_READ_OWN'
  | 'WORK_REQUEST_UPDATE'
  | 'WORK_REQUEST_VALIDATE'
  | 'WORK_ORDER_CREATE'
  | 'WORK_ORDER_READ_ALL'
  | 'WORK_ORDER_READ_ASSIGNED'
  | 'WORK_ORDER_UPDATE_ALL'
  | 'WORK_ORDER_UPDATE_ASSIGNED'
  | 'WORK_ORDER_VALIDATE'
  | 'PREVENTIVE_READ'
  | 'PREVENTIVE_WRITE'
  | 'STOCK_READ'
  | 'STOCK_ISSUE'
  | 'STOCK_WRITE'
  | 'STOCK_VALIDATE'
  | 'KPI_READ_ALL'
  | 'KPI_READ_OWN'
  | 'KPI_READ_STOCK'
  | 'USER_MANAGE'
  | 'REFERENTIAL_MANAGE'

export interface Ref {
  id: string
  code: string
  name: string
}

export interface Me {
  id: string
  email: string
  firstName: string
  lastName: string
  preferredLanguage: 'fr' | 'ar' | 'en'
  site: Ref | null
  roles: RoleCode[]
  permissions: Permission[]
  /** PASSWORD (back-office) ou PIN (portail opérateur, portée réduite à OPERATOR — ADR 0008). */
  authMethod?: 'PASSWORD' | 'PIN'
  employeeNumber?: string | null
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  sort: string[]
}

export interface User {
  id: string
  email: string
  firstName: string
  lastName: string
  phone: string | null
  preferredLanguage: 'fr' | 'ar' | 'en'
  site: Ref | null
  hourlyRate: number | null
  active: boolean
  locked: boolean
  lockedUntil: string | null
  lastLoginAt: string | null
  roles: RoleCode[]
  /** Matricule (portail opérateur). */
  employeeNumber: string | null
  /** Un PIN est défini ; sa valeur n'est jamais renvoyée. */
  hasPin: boolean
  pinLocked: boolean
  pinUpdatedAt: string | null
  createdAt: string
  updatedAt: string
  version: number
}

export interface Role {
  code: RoleCode
  labelFr: string
  labelAr: string
  permissions: Permission[]
}

export interface Site {
  id: string
  code: string
  name: string
  city: string | null
  address: string | null
  version: number
}

export interface Area {
  id: string
  site: Ref
  parent: Ref | null
  code: string
  name: string
  type: 'WORKSHOP' | 'LINE'
  version: number
}

export interface Supplier {
  id: string
  name: string
}

// --- Module Équipements (EF-01 à EF-07) ---

export const EQUIPMENT_STATUSES = ['RUNNING', 'DOWN', 'UNDER_MAINTENANCE', 'OUT_OF_SERVICE'] as const
export type EquipmentStatus = (typeof EQUIPMENT_STATUSES)[number]

export const CRITICALITIES = ['A', 'B', 'C'] as const
export type Criticality = (typeof CRITICALITIES)[number]

export const EQUIPMENT_FAMILIES = [
  'PRESS', 'COMPRESSOR', 'CONVEYOR', 'CNC_LATHE', 'CNC_MILL', 'OVEN', 'PUMP', 'ROBOT',
  'INJECTION_MOLDING', 'PACKAGING', 'GENERATOR', 'CHILLER', 'WELDING', 'BOILER', 'OTHER',
] as const
export type EquipmentFamily = (typeof EQUIPMENT_FAMILIES)[number]

export interface OptionalCodeRef {
  id: string
  code: string | null
  name: string
}

export interface Equipment {
  id: string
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
  warrantyEndDate: string | null
  site: Ref
  workshop: Ref
  area: Ref
  parent: Ref | null
  supplier: OptionalCodeRef | null
  /** Contenu du QR code ; synchronisé vers le mobile pour retrouver l'équipement hors ligne. */
  qrToken: string
  qrUrl: string
  createdAt: string
  updatedAt: string
  version: number
}

export type TreeNodeType = 'SITE' | 'WORKSHOP' | 'LINE' | 'EQUIPMENT'

export interface EquipmentTreeNode {
  id: string
  type: TreeNodeType
  code: string
  name: string
  status: EquipmentStatus | null
  criticality: Criticality | null
  children: EquipmentTreeNode[]
}

export const DOCUMENT_TYPES = ['MANUAL', 'SCHEMATIC', 'PHOTO', 'SAFETY'] as const
export type DocumentType = (typeof DOCUMENT_TYPES)[number]

export interface EquipmentDocument {
  id: string
  equipmentId: string
  docType: DocumentType
  title: string
  fileName: string
  contentType: string
  sizeBytes: number
  createdAt: string
}

export type MeterKind = 'COUNTER' | 'GAUGE'

export interface Meter {
  id: string
  equipmentId: string
  name: string
  kind: MeterKind
  unit: string
  currentValue: number | null
  lastReadingAt: string | null
  version: number
}

export interface MeterReading {
  id: string
  meterId: string
  value: number
  readAt: string
  source: 'MANUAL' | 'CSV' | 'IOT'
  recordedBy: string | null
  createdAt: string
}

export interface HistoryEvent {
  type: 'WORK_REQUEST' | 'WORK_ORDER' | 'PART_CONSUMPTION'
  id: string
  occurredAt: string
  reference: string
  title: string
  status: string
  quantity: number | null
  cost: number | null
}

export interface EquipmentHistory {
  equipmentId: string
  events: HistoryEvent[]
  totals: {
    workRequests: number
    workOrders: number
    laborCost: number | null
    partsCost: number | null
    externalCost: number | null
    totalCost: number | null
  }
}

// --- Module Interventions (EF-10 à EF-18, EI-07) ---

export const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'] as const
export type Priority = (typeof PRIORITIES)[number]

export const WORK_REQUEST_STATUSES = ['NEW', 'ACCEPTED', 'REJECTED', 'CONVERTED'] as const
export type WorkRequestStatus = (typeof WORK_REQUEST_STATUSES)[number]

export type WorkRequestSource = 'QR' | 'WEB' | 'MOBILE' | 'VOICE' | 'WHATSAPP'

/** Ordre des colonnes du Kanban (ADR 0009). */
export const WORK_ORDER_STATUSES = ['NEW', 'PLANNED', 'IN_PROGRESS', 'WAITING_PARTS', 'DONE', 'CLOSED', 'CANCELLED'] as const
export type WorkOrderStatus = (typeof WORK_ORDER_STATUSES)[number]

export const WORK_ORDER_TYPES = ['CORRECTIVE', 'PREVENTIVE', 'IMPROVEMENT', 'INSPECTION'] as const
export type WorkOrderType = (typeof WORK_ORDER_TYPES)[number]
/** PREVENTIVE est réservé aux plans préventifs (phase 4). */
export const MANUAL_WORK_ORDER_TYPES = ['CORRECTIVE', 'IMPROVEMENT', 'INSPECTION'] as const

export const FAILURE_CODE_TYPES = ['SYMPTOM', 'CAUSE', 'REMEDY'] as const
export type FailureCodeType = (typeof FAILURE_CODE_TYPES)[number]

export type AttachmentKind = 'PHOTO_BEFORE' | 'PHOTO_AFTER' | 'PHOTO' | 'SIGNATURE' | 'LOTO_PROOF' | 'VIDEO' | 'DOCUMENT'

export type NotificationType = 'WORK_REQUEST_CREATED' | 'WORK_REQUEST_REJECTED' | 'WORK_ORDER_ASSIGNED'

export interface PersonRef {
  id: string
  name: string | null
}

export interface EquipmentRef {
  id: string
  code: string
  name: string
  criticality: Criticality
  status: EquipmentStatus
  areaName: string | null
}

export interface FailureCodeRef {
  id: string
  type: FailureCodeType
  code: string
  labelFr: string
  labelAr: string | null
}

export interface FailureCode extends FailureCodeRef {
  equipmentFamily: EquipmentFamily | null
  updatedAt: string
  version: number
}

export interface WorkRequest {
  id: string
  number: string
  equipment: EquipmentRef
  requestedBy: PersonRef
  description: string
  urgency: Priority
  equipmentStopped: boolean
  observedAt: string
  source: WorkRequestSource
  status: WorkRequestStatus
  symptomCode: FailureCodeRef | null
  reviewedBy: PersonRef | null
  reviewedAt: string | null
  rejectionReason: string | null
  workOrder: { id: string; number: string } | null
  photoCount: number
  createdAt: string
  updatedAt: string
  version: number
}

export interface Attachment {
  id: string
  kind: AttachmentKind
  fileName: string
  contentType: string
  sizeBytes: number
  uploadedBy: string | null
  createdAt: string
}

export interface AssigneeRef {
  id: string
  name: string
  lead: boolean
}

export interface WorkOrderSummary {
  id: string
  number: string
  title: string
  type: WorkOrderType
  priority: Priority
  status: WorkOrderStatus
  equipment: EquipmentRef
  plannedStart: string | null
  dueAt: string | null
  estimatedMinutes: number | null
  assignees: AssigneeRef[]
  lotoRequired: boolean
  lotoCompleted: boolean
  workRequestId: string | null
  downtimeStart: string | null
  downtimeEnd: string | null
  createdAt: string
  updatedAt: string
  version: number
  /** Statuts atteignables par l'utilisateur courant (colonnes autorisées du Kanban). */
  allowedTransitions: WorkOrderStatus[]
}

export interface StatusChange {
  id: string
  fromStatus: WorkOrderStatus | null
  toStatus: WorkOrderStatus
  changedBy: PersonRef | null
  changedAt: string
  comment: string | null
}

export interface Labor {
  id: string
  technician: PersonRef
  startedAt: string
  finishedAt: string | null
  minutes: number
  notes: string | null
}

export interface LockoutStep {
  id: string
  position: number
  labelFr: string
  labelAr: string | null
  checkedBy: PersonRef | null
  checkedAt: string | null
}

export interface Lockout {
  required: boolean
  completed: boolean
  completedAt: string | null
  completedBy: PersonRef | null
  proofPhoto: boolean
  steps: LockoutStep[]
}

export interface WorkOrderDetail {
  summary: WorkOrderSummary
  description: string | null
  requiredSkills: string[]
  actualStart: string | null
  actualEnd: string | null
  downtimeMinutes: number | null
  symptomCode: FailureCodeRef | null
  causeCode: FailureCodeRef | null
  remedyCode: FailureCodeRef | null
  actionReport: string | null
  externalCost: number | null
  createdBy: PersonRef | null
  closedBy: PersonRef | null
  closedAt: string | null
  workRequestNumber: string | null
  lockout: Lockout
  labor: Labor[]
  totalLaborMinutes: number
  attachments: Attachment[]
  statusHistory: StatusChange[]
}

export interface Technician {
  id: string
  name: string
  siteCode: string | null
}

export interface WorkloadDay {
  date: string
  workOrders: number
  plannedMinutes: number
}

export interface Workload {
  from: string
  to: string
  zone: string
  technicians: (Technician & { days: WorkloadDay[] })[]
}

export interface AppNotification {
  id: string
  type: NotificationType
  entityType: 'WorkRequest' | 'WorkOrder' | string
  entityId: string
  payload: Record<string, unknown>
  createdAt: string
  readAt: string | null
}

export interface LockoutChecklistItem {
  id: string
  position: number
  labelFr: string
  labelAr: string | null
  equipmentFamily: EquipmentFamily | null
  active: boolean
  updatedAt: string
}
