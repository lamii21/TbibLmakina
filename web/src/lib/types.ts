export type RoleCode = 'ADMIN' | 'MAINTENANCE_MANAGER' | 'TECHNICIAN' | 'OPERATOR' | 'STOREKEEPER' | 'MANAGEMENT'

/** Permissions renvoyées par /api/auth/me (miroir de Permission.java, matrice §3.1). */
export type Permission =
  | 'EQUIPMENT_READ'
  | 'EQUIPMENT_WRITE'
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
