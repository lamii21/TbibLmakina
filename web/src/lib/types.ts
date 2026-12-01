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
