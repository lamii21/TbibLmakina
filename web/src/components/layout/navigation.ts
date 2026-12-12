import {
  BarChart3,
  CalendarClock,
  CalendarRange,
  ClipboardList,
  Factory,
  LayoutDashboard,
  ListChecks,
  RefreshCwOff,
  Siren,
  Lock,
  Package,
  PackageOpen,
  PackagePlus,
  ShoppingCart,
  TriangleAlert,
  Users,
  type LucideIcon,
} from 'lucide-react'
import type { Permission } from '@/lib/types'

export interface NavItem {
  to: string
  /** Clé i18n du libellé. */
  labelKey: string
  icon: LucideIcon
  /** Visible si l'utilisateur possède AU MOINS UNE de ces permissions (vide = tout le monde). */
  anyOf: Permission[]
  /** Module pas encore développé : affiché mais désactivé. */
  comingSoon?: boolean
  /** Actif seulement sur ce chemin exact (entrée parente d'autres entrées du menu). */
  end?: boolean
}

export interface NavSection {
  titleKey?: string
  items: NavItem[]
}

/** Menu latéral : chaque entrée suit la matrice des droits §3.1 (permissions de /api/auth/me). */
export const NAVIGATION: NavSection[] = [
  {
    items: [
      { to: '/', labelKey: 'nav.dashboard', icon: LayoutDashboard, anyOf: [] },
      { to: '/equipment', labelKey: 'nav.equipment', icon: Factory, anyOf: ['EQUIPMENT_READ'] },
      {
        to: '/work-requests',
        labelKey: 'nav.workRequests',
        icon: TriangleAlert,
        anyOf: ['WORK_REQUEST_READ_ALL', 'WORK_REQUEST_READ_OWN'],
      },
      {
        to: '/work-orders',
        labelKey: 'nav.workOrders',
        icon: ClipboardList,
        anyOf: ['WORK_ORDER_READ_ALL', 'WORK_ORDER_READ_ASSIGNED'],
      },
      { to: '/planning', labelKey: 'nav.planning', icon: CalendarRange, anyOf: ['WORK_ORDER_READ_ALL'] },
      { to: '/preventive', labelKey: 'nav.preventive', icon: CalendarClock, anyOf: ['PREVENTIVE_READ'] },
      { to: '/alerts', labelKey: 'nav.alerts', icon: Siren, anyOf: ['WORK_REQUEST_READ_ALL'] },
      { to: '/sync-conflicts', labelKey: 'nav.syncConflicts', icon: RefreshCwOff, anyOf: ['WORK_ORDER_VALIDATE'] },
      {
        to: '/kpi',
        labelKey: 'nav.kpi',
        icon: BarChart3,
        anyOf: ['KPI_READ_ALL', 'KPI_READ_OWN', 'KPI_READ_STOCK'],
        comingSoon: true,
      },
    ],
  },
  {
    titleKey: 'nav.stock',
    items: [
      { to: '/stock', labelKey: 'nav.parts', icon: Package, anyOf: ['STOCK_READ'], end: true },
      { to: '/stock/receipts', labelKey: 'nav.receipts', icon: PackagePlus, anyOf: ['STOCK_WRITE'] },
      { to: '/stock/purchase-requests', labelKey: 'nav.purchaseRequests', icon: ShoppingCart, anyOf: ['STOCK_READ'] },
      { to: '/stock/alerts', labelKey: 'nav.stockAlerts', icon: PackageOpen, anyOf: ['STOCK_READ'] },
    ],
  },
  {
    titleKey: 'nav.administration',
    items: [
      { to: '/admin/users', labelKey: 'nav.users', icon: Users, anyOf: ['USER_MANAGE'] },
      { to: '/admin/failure-codes', labelKey: 'nav.failureCodes', icon: ListChecks, anyOf: ['REFERENTIAL_MANAGE'] },
      { to: '/admin/lockout-checklist', labelKey: 'nav.lockoutChecklist', icon: Lock, anyOf: ['REFERENTIAL_MANAGE'] },
    ],
  },
]

export function visibleNavigation(hasPermission: (...p: Permission[]) => boolean): NavSection[] {
  return NAVIGATION.map((section) => ({
    ...section,
    items: section.items.filter((item) => item.anyOf.length === 0 || hasPermission(...item.anyOf)),
  })).filter((section) => section.items.length > 0)
}
