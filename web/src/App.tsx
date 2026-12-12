import { lazy, Suspense, type ComponentType, type ReactNode } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { RequireAuth, RequirePermission } from '@/auth/guards'
import { useAuth } from '@/auth/useAuth'
import { PageLoading } from '@/components/PageLoading'
import type { Permission } from '@/lib/types'

/**
 * Code splitting par route : chaque page est un morceau JavaScript chargé à la demande.
 * Le portail opérateur (téléphone, souvent en 4G d'usine) ne télécharge ni le back-office ni
 * son layout. Les modules exportent des composants nommés, d'où le petit adaptateur.
 */
// `any` : forme imposée par React.lazy ; les props réelles de chaque page restent vérifiées à l'usage.
// eslint-disable-next-line @typescript-eslint/no-explicit-any
function lazyPage<M extends Record<K, ComponentType<any>>, K extends keyof M>(load: () => Promise<M>, name: K) {
  return lazy(async () => ({ default: (await load())[name] }))
}

const AppLayout = lazyPage(() => import('@/components/layout/AppLayout'), 'AppLayout')
const HomePage = lazyPage(() => import('@/pages/HomePage'), 'HomePage')
const LoginPage = lazyPage(() => import('@/pages/LoginPage'), 'LoginPage')
const NotFoundPage = lazyPage(() => import('@/pages/NotFoundPage'), 'NotFoundPage')
const FailureCodesPage = lazyPage(() => import('@/pages/admin/FailureCodesPage'), 'FailureCodesPage')
const LockoutChecklistPage = lazyPage(() => import('@/pages/admin/LockoutChecklistPage'), 'LockoutChecklistPage')
const UsersPage = lazyPage(() => import('@/pages/admin/UsersPage'), 'UsersPage')
const EquipmentDetailPage = lazyPage(() => import('@/pages/equipment/EquipmentDetailPage'), 'EquipmentDetailPage')
const EquipmentFormPage = lazyPage(() => import('@/pages/equipment/EquipmentFormPage'), 'EquipmentFormPage')
const EquipmentListPage = lazyPage(() => import('@/pages/equipment/EquipmentListPage'), 'EquipmentListPage')
const AlertsPage = lazyPage(() => import('@/pages/alerts/AlertsPage'), 'AlertsPage')
const SyncConflictsPage = lazyPage(() => import('@/pages/sync-conflicts/SyncConflictsPage'), 'SyncConflictsPage')
const PartDetailPage = lazyPage(() => import('@/pages/stock/PartDetailPage'), 'PartDetailPage')
const PartsPage = lazyPage(() => import('@/pages/stock/PartsPage'), 'PartsPage')
const PurchaseRequestsPage = lazyPage(() => import('@/pages/stock/PurchaseRequestsPage'), 'PurchaseRequestsPage')
const ReceiptPage = lazyPage(() => import('@/pages/stock/ReceiptPage'), 'ReceiptPage')
const StockAlertsPage = lazyPage(() => import('@/pages/stock/StockAlertsPage'), 'StockAlertsPage')
const PortalHomePage = lazyPage(() => import('@/pages/portal/PortalPages'), 'PortalHomePage')
const QrPortalPage = lazyPage(() => import('@/pages/portal/PortalPages'), 'QrPortalPage')
const ForecastPage = lazyPage(() => import('@/pages/preventive/ForecastPage'), 'ForecastPage')
const PlanDetailPage = lazyPage(() => import('@/pages/preventive/PlanDetailPage'), 'PlanDetailPage')
const PlanFormPage = lazyPage(() => import('@/pages/preventive/PlanFormPage'), 'PlanFormPage')
const PreventivePlansPage = lazyPage(() => import('@/pages/preventive/PreventivePlansPage'), 'PreventivePlansPage')
const PlanningPage = lazyPage(() => import('@/pages/work-orders/PlanningPage'), 'PlanningPage')
const WorkOrderDetailPage = lazyPage(() => import('@/pages/work-orders/WorkOrderDetailPage'), 'WorkOrderDetailPage')
const WorkOrdersPage = lazyPage(() => import('@/pages/work-orders/WorkOrdersPage'), 'WorkOrdersPage')
const WorkRequestsPage = lazyPage(() => import('@/pages/work-requests/WorkRequestsPage'), 'WorkRequestsPage')

const guard = (permission: Permission, page: ReactNode) => (
  <RequirePermission permission={permission}>{page}</RequirePermission>
)

function Dashboard() {
  const { user } = useAuth()
  // Une session PIN ne donne accès qu'au portail opérateur (ADR 0008).
  if (user?.authMethod === 'PIN') return <Navigate to="/portal" replace />
  return <HomePage greetingName={user?.firstName} />
}

export function App() {
  return (
    <Suspense fallback={<PageLoading />}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        {/* Portail opérateur (téléphone) : connexion matricule + PIN intégrée, hors du back-office. */}
        {/* Cible des QR codes imprimés : http://PUBLIC_HOST:3000/q/<qrToken> */}
        <Route path="/q/:token" element={<QrPortalPage />} />
        <Route path="/portal" element={<PortalHomePage />} />
        <Route
          element={
            <RequireAuth>
              <AppLayout />
            </RequireAuth>
          }
        >
          <Route index element={<Dashboard />} />
          <Route path="admin/users" element={guard('USER_MANAGE', <UsersPage />)} />
          <Route path="admin/failure-codes" element={guard('REFERENTIAL_MANAGE', <FailureCodesPage />)} />
          <Route path="admin/lockout-checklist" element={guard('REFERENTIAL_MANAGE', <LockoutChecklistPage />)} />
          <Route path="equipment" element={guard('EQUIPMENT_READ', <EquipmentListPage />)} />
          <Route path="equipment/new" element={guard('EQUIPMENT_WRITE', <EquipmentFormPage />)} />
          <Route path="equipment/:id" element={guard('EQUIPMENT_READ', <EquipmentDetailPage />)} />
          <Route path="equipment/:id/edit" element={guard('EQUIPMENT_WRITE', <EquipmentFormPage />)} />
          <Route path="work-requests" element={<AnyOf permissions={['WORK_REQUEST_READ_ALL', 'WORK_REQUEST_READ_OWN']}><WorkRequestsPage /></AnyOf>} />
          <Route path="work-orders" element={<AnyOf permissions={['WORK_ORDER_READ_ALL', 'WORK_ORDER_READ_ASSIGNED']}><WorkOrdersPage /></AnyOf>} />
          <Route path="work-orders/:id" element={<AnyOf permissions={['WORK_ORDER_READ_ALL', 'WORK_ORDER_READ_ASSIGNED']}><WorkOrderDetailPage /></AnyOf>} />
          <Route path="planning" element={guard('WORK_ORDER_READ_ALL', <PlanningPage />)} />
          <Route path="preventive" element={guard('PREVENTIVE_READ', <PreventivePlansPage />)} />
          <Route path="preventive/forecast" element={guard('PREVENTIVE_READ', <ForecastPage />)} />
          <Route path="preventive/new" element={guard('PREVENTIVE_WRITE', <PlanFormPage />)} />
          <Route path="preventive/:id" element={guard('PREVENTIVE_READ', <PlanDetailPage />)} />
          <Route path="preventive/:id/edit" element={guard('PREVENTIVE_WRITE', <PlanFormPage />)} />
          <Route path="alerts" element={guard('WORK_REQUEST_READ_ALL', <AlertsPage />)} />
          <Route path="sync-conflicts" element={guard('WORK_ORDER_VALIDATE', <SyncConflictsPage />)} />
          <Route path="stock" element={guard('STOCK_READ', <PartsPage />)} />
          <Route path="stock/parts/:id" element={guard('STOCK_READ', <PartDetailPage />)} />
          <Route path="stock/receipts" element={guard('STOCK_WRITE', <ReceiptPage />)} />
          <Route path="stock/purchase-requests" element={guard('STOCK_READ', <PurchaseRequestsPage />)} />
          <Route path="stock/alerts" element={guard('STOCK_READ', <StockAlertsPage />)} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </Suspense>
  )
}

/** Page visible avec au moins une des permissions (lecture de tout ou des siens). */
function AnyOf({ permissions, children }: { permissions: Permission[]; children: ReactNode }) {
  const { hasPermission } = useAuth()
  return hasPermission(...permissions) ? <>{children}</> : guard(permissions[0]!, children)
}
