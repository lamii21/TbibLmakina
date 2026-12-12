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
  /** Mesure MQTT reliée (runHours, cycles, temperature), ADR 0012. */
  telemetryKey: string | null
  /** Seuils d'alerte d'une jauge (ADR 0011). */
  alertLow: number | null
  alertHigh: number | null
}

export interface MeterSeriesPoint {
  t: string
  /** Moyenne du pas (jauge) ou dernière valeur (compteur). */
  value: number
  min: number
  max: number
  count: number
}

export interface MeterSeries {
  meterId: string
  kind: MeterKind
  unit: string
  from: string
  to: string
  bucketMinutes: number
  points: MeterSeriesPoint[]
}

export interface MeterReading {
  id: string
  meterId: string
  value: number
  readAt: string
  source: 'MANUAL' | 'CSV' | 'IOT'
  recordedBy: string | null
  createdAt: string
  /** Maximum de la minute (relevé IoT agrégé d'une jauge). */
  maxValue: number | null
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

export type AttachmentKind =
  | 'PHOTO_BEFORE'
  | 'PHOTO_AFTER'
  | 'PHOTO'
  | 'SIGNATURE'
  | 'LOTO_PROOF'
  | 'TASK_PHOTO'
  | 'VIDEO'
  | 'DOCUMENT'

export type NotificationType =
  | 'WORK_REQUEST_CREATED'
  | 'WORK_REQUEST_REJECTED'
  | 'WORK_ORDER_ASSIGNED'
  | 'PREVENTIVE_WORK_ORDER_GENERATED'
  | 'ALERT_RAISED'
  | 'STOCK_BELOW_MINIMUM'
  | 'WORK_ORDER_RESERVATION_TRANSFERRED'
  | 'STOCK_DISCREPANCY'
  | 'SYNC_CONFLICT'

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
  /** OT préventif : plan d'origine. */
  preventivePlan: { id: string; name: string } | null
  /** Avancement de la gamme opératoire (total 0 sans gamme). */
  tasks: { total: number; done: number; outOfRange: number }
  meterValueAtCompletion: number | null
  /** Coût des pièces sorties (MAD) ; null sans KPI_READ_ALL / KPI_READ_STOCK. */
  partsCost?: number | null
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

// --- Préventif (EF-20 à EF-24) ---

export const TRIGGER_TYPES = ['CALENDAR', 'METER', 'MIXED'] as const
export type TriggerType = (typeof TRIGGER_TYPES)[number]

export const INTERVAL_UNITS = ['DAY', 'WEEK', 'MONTH'] as const
export type IntervalUnit = (typeof INTERVAL_UNITS)[number]

export const TASK_TYPES = ['CHECK', 'MEASURE', 'PHOTO'] as const
export type TaskType = (typeof TASK_TYPES)[number]

export type DueReason = 'CALENDAR' | 'METER'

export interface PlanEquipmentRef {
  id: string
  code: string
  name: string
  siteId: string | null
  siteCode: string | null
}

export interface PlanMeterRef {
  id: string
  name: string
  unit: string
  currentValue: number | null
  lastReadingAt: string | null
}

export interface PlanWorkOrderRef {
  id: string
  number: string
  status: WorkOrderStatus
  plannedStart: string | null
  dueAt: string | null
  actualEnd: string | null
  meterValueAtCompletion: number | null
  closedAt: string | null
}

export interface PlanSchedule {
  lastDoneDate: string | null
  lastDoneMeterValue: number | null
  nextDueDate: string | null
  nextDueMeterValue: number | null
  projectedMeterDueDate: string | null
  effectiveDueDate: string | null
  meterRatePerDay: number | null
  overdueDays: number
  overdueMeterUnits: number | null
  overdue: boolean
  dueNow: boolean
  reason: DueReason | null
}

export interface PlanSummary {
  id: string
  equipment: PlanEquipmentRef
  name: string
  triggerType: TriggerType
  intervalValue: number | null
  intervalUnit: IntervalUnit | null
  meter: PlanMeterRef | null
  meterInterval: number | null
  leadTimeDays: number
  priority: Priority
  estimatedMinutes: number | null
  defaultTechnician: PersonRef | null
  active: boolean
  taskCount: number
  schedule: PlanSchedule
  openWorkOrder: PlanWorkOrderRef | null
  lastGeneratedAt: string | null
  version: number
}

export interface PlanTask {
  id: string
  position: number
  type: TaskType
  label: string
  unit: string | null
  minValue: number | null
  maxValue: number | null
}

export interface PlanDetail {
  summary: PlanSummary
  description: string | null
  requiredSkills: string[]
  startDate: string
  meterStartValue: number | null
  tasks: PlanTask[]
  createdAt: string
  updatedAt: string
}

export interface ForecastItem {
  planId: string
  planName: string
  equipment: PlanEquipmentRef
  date: string
  reason: DueReason | null
  overdue: boolean
  estimatedMinutes: number | null
  workOrder: PlanWorkOrderRef | null
}

export interface Forecast {
  from: string
  to: string
  zone: string
  items: ForecastItem[]
  days: { date: string; occurrences: number; plannedMinutes: number }[]
}

/** Étape de gamme d'un OT (EF-23). */
export interface WorkOrderTask {
  id: string
  position: number
  type: TaskType
  label: string
  unit: string | null
  minValue: number | null
  maxValue: number | null
  measuredValue: number | null
  outOfRange: boolean
  done: boolean
  doneBy: PersonRef | null
  doneAt: string | null
  comment: string | null
  photo: Attachment | null
  workRequest: { id: string; number: string } | null
  version: number
}

// --- Alertes de seuil (EI-15, ADR 0011) ---

export const ALERT_STATUSES = ['NEW', 'ACKNOWLEDGED', 'RESOLVED'] as const
export type AlertStatus = (typeof ALERT_STATUSES)[number]
export type AlertType = 'THRESHOLD_HIGH' | 'THRESHOLD_LOW'

export interface Alert {
  id: string
  equipment: { id: string; code: string; name: string; siteId: string | null }
  meter: { id: string; name: string; unit: string }
  type: AlertType
  status: AlertStatus
  threshold: number
  triggerValue: number
  peakValue: number
  lastValue: number
  raisedAt: string
  lastValueAt: string
  acknowledgedBy: PersonRef | null
  acknowledgedAt: string | null
  resolvedAt: string | null
  workRequest: { id: string; number: string; status: WorkRequestStatus } | null
  version: number
}

export interface AlertSummary {
  newCount: number
  acknowledgedCount: number
}

// --- Stock (EF-30 à EF-34, EI-14, ADR 0013) ---

export const PART_CATEGORIES = [
  'BEARING', 'BELT', 'FILTER', 'LUBRICANT', 'SEAL', 'ELECTRICAL', 'HYDRAULIC', 'PNEUMATIC', 'SENSOR', 'FASTENER',
  'CONSUMABLE', 'OTHER',
] as const
export type PartCategory = (typeof PART_CATEGORIES)[number]

export const MOVEMENT_TYPES = ['RECEIPT', 'ISSUE', 'RETURN', 'ADJUSTMENT'] as const
export type MovementType = (typeof MOVEMENT_TYPES)[number]

export const PURCHASE_REQUEST_STATUSES = ['DRAFT', 'SENT', 'RECEIVED', 'CANCELLED'] as const
export type PurchaseRequestStatus = (typeof PURCHASE_REQUEST_STATUSES)[number]

export interface OpenPurchaseRequestRef {
  id: string
  number: string
  status: PurchaseRequestStatus
}

export interface Part {
  id: string
  reference: string
  name: string
  description: string | null
  category: PartCategory
  unit: string
  warehouse: string | null
  aisle: string | null
  bin: string | null
  /** PMP en MAD (4 décimales). */
  averageUnitCost: number
  minStock: number
  safetyStock: number
  reorderQuantity: number | null
  quantityOnHand: number
  quantityReserved: number
  quantityAvailable: number
  belowMinimum: boolean
  stockValue: number
  abcClass: 'A' | 'B' | 'C' | null
  criticality: Criticality
  preferredSupplier: { id: string; name: string } | null
  hasPhoto: boolean
  openPurchaseRequest: OpenPurchaseRequestRef | null
  createdAt: string
  updatedAt: string
  version: number
}

export interface PartSupplier {
  supplierId: string
  supplierName: string
  supplierReference: string | null
  unitPrice: number | null
  leadTimeDays: number | null
  preferred: boolean
}

export interface CompatibleEquipment {
  id: string
  code: string
  name: string
  family: string
}

export interface EquipmentPart {
  id: string
  reference: string
  name: string
  category: PartCategory
  unit: string
  quantityAvailable: number
  belowMinimum: boolean
}

export interface PartReservation {
  workOrderId: string
  number: string
  status: WorkOrderStatus
  title: string
  plannedStart: string | null
  equipmentCode: string
  equipmentName: string
  quantityReserved: number
}

export interface StockMovement {
  id: string
  partId: string
  partReference: string
  partName: string
  type: MovementType
  quantity: number
  /** Effet sur le stock physique (négatif pour une sortie). */
  signedQuantity: number
  unitCost: number
  value: number
  workOrder: { id: string; number: string } | null
  purchaseRequest: { id: string; number: string } | null
  performedBy: PersonRef | null
  occurredAt: string
  reason: string | null
  createdAt: string
}

export interface MovementResult {
  movement: StockMovement | null
  part: Part
  replayed: boolean
}

export type LeadTimeSource = 'PART_SUPPLIER' | 'SUPPLIER' | 'DEFAULT'

export interface ReorderPoint {
  partId: string
  from: string
  to: string
  windowDays: number
  consumedQuantity: number
  averageDailyConsumption: number
  leadTimeDays: number
  leadTimeSource: LeadTimeSource
  supplier: { id: string; name: string } | null
  safetyStock: number
  reorderPoint: number
  orderCycleDays: number
  quantityAvailable: number
  suggestedQuantity: number
  belowReorderPoint: boolean
  reorderPointFormula: string
  suggestedQuantityFormula: string
}

export interface StockAlert {
  partId: string
  reference: string
  name: string
  unit: string
  category: PartCategory
  criticality: Criticality
  quantityOnHand: number
  quantityReserved: number
  quantityAvailable: number
  minStock: number
  shortage: number
  openPurchaseRequest: OpenPurchaseRequestRef | null
}

export interface PurchaseRequest {
  id: string
  number: string
  part: { id: string; reference: string; name: string; unit: string }
  supplier: { id: string; name: string } | null
  quantity: number
  unitPrice: number | null
  estimatedTotal: number | null
  status: PurchaseRequestStatus
  autoGenerated: boolean
  requestedBy: PersonRef | null
  sentBy: PersonRef | null
  sentAt: string | null
  receivedBy: PersonRef | null
  receivedAt: string | null
  receivedQuantity: number | null
  cancelledAt: string | null
  notes: string | null
  createdAt: string
  version: number
}

export interface WorkOrderPartLine {
  partId: string
  reference: string
  name: string
  unit: string
  quantityReserved: number
  quantityIssued: number
  quantityAvailable: number
  cost: number | null
}

export interface WorkOrderParts {
  workOrderId: string
  status: WorkOrderStatus
  lines: WorkOrderPartLine[]
  movements: StockMovement[]
  partsCost: number | null
  can: { reserve: boolean; issue: boolean; giveBack: boolean; transfer: boolean }
}

export interface StockValuation {
  at: string
  parts: number
  totalValue: number
  byCategory: { key: string; parts: number; value: number }[]
  byWarehouse: { key: string; parts: number; value: number }[]
}

// --- Conflits de synchronisation (phase 7, ADR 0015) ---

export const SYNC_CONFLICT_KINDS = ['FIELD', 'LATE_UPDATE', 'STATUS_ROLLBACK', 'CANCELLED_WORK', 'LATE_ADDITION'] as const
export type SyncConflictKind = (typeof SYNC_CONFLICT_KINDS)[number]
export type SyncConflictStatus = 'OPEN' | 'RESOLVED'
export type SyncConflictResolution = 'KEEP_SERVER' | 'TAKE_MOBILE'

/** Étape de gamme d'un conflit. */
export interface SyncConflictTask {
  label: string
  type: 'CHECK' | 'MEASURE' | 'PHOTO'
  unit: string | null
  minValue: number | null
  maxValue: number | null
}

/** Élément d'un ajout tardif : temps, photo ou mouvement de pièce. */
export interface SyncConflictSubject {
  entity: 'LABOR' | 'ATTACHMENT' | 'STOCK_MOVEMENT'
  id: string | null
  startedAt: string | null
  finishedAt: string | null
  minutes: number | null
  attachmentKind: AttachmentKind | null
  fileName: string | null
  movementType: 'ISSUE' | 'RETURN' | null
  quantity: number | null
  partReference: string | null
  partName: string | null
  unit: string | null
  removedAt: string | null
  discarded: boolean
}

export interface SyncConflict {
  id: string
  workOrderId: string
  workOrderNumber: string | null
  equipmentCode: string | null
  taskId: string | null
  technician: PersonRef | null
  kind: SyncConflictKind
  field: string | null
  baseValue: string | null
  mobileValue: string | null
  serverValue: string | null
  payload: Record<string, unknown> | null
  status: SyncConflictStatus
  resolution: SyncConflictResolution | null
  resolvedBy: PersonRef | null
  resolvedAt: string | null
  resolutionComment: string | null
  createdAt: string
  version: number
  workOrderStatus: WorkOrderStatus | null
  currentValue: string | null
  task: SyncConflictTask | null
  subject: SyncConflictSubject | null
  /** Annulation ouverte : ajouts tardifs nés de l'annulation, tranchés avec elle si elle est appliquée. */
  linkedAdditions: number
}
