import { Navigate, Route, Routes } from 'react-router-dom'
import { RequireAuth, RequirePermission } from '@/auth/guards'
import { useAuth } from '@/auth/useAuth'
import { AppLayout } from '@/components/layout/AppLayout'
import { HomePage } from '@/pages/HomePage'
import { LoginPage } from '@/pages/LoginPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { FailureCodesPage } from '@/pages/admin/FailureCodesPage'
import { LockoutChecklistPage } from '@/pages/admin/LockoutChecklistPage'
import { UsersPage } from '@/pages/admin/UsersPage'
import { EquipmentDetailPage } from '@/pages/equipment/EquipmentDetailPage'
import { EquipmentFormPage } from '@/pages/equipment/EquipmentFormPage'
import { EquipmentListPage } from '@/pages/equipment/EquipmentListPage'
import { AlertsPage } from '@/pages/alerts/AlertsPage'
import { PartDetailPage } from '@/pages/stock/PartDetailPage'
import { PartsPage } from '@/pages/stock/PartsPage'
import { PurchaseRequestsPage } from '@/pages/stock/PurchaseRequestsPage'
import { ReceiptPage } from '@/pages/stock/ReceiptPage'
import { StockAlertsPage } from '@/pages/stock/StockAlertsPage'
import { PortalHomePage, QrPortalPage } from '@/pages/portal/PortalPages'
import { ForecastPage } from '@/pages/preventive/ForecastPage'
import { PlanDetailPage } from '@/pages/preventive/PlanDetailPage'
import { PlanFormPage } from '@/pages/preventive/PlanFormPage'
import { PreventivePlansPage } from '@/pages/preventive/PreventivePlansPage'
import { PlanningPage } from '@/pages/work-orders/PlanningPage'
import { WorkOrderDetailPage } from '@/pages/work-orders/WorkOrderDetailPage'
import { WorkOrdersPage } from '@/pages/work-orders/WorkOrdersPage'
import { WorkRequestsPage } from '@/pages/work-requests/WorkRequestsPage'
import type { Permission } from '@/lib/types'
import type { ReactNode } from 'react'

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
        <Route path="stock" element={guard('STOCK_READ', <PartsPage />)} />
        <Route path="stock/parts/:id" element={guard('STOCK_READ', <PartDetailPage />)} />
        <Route path="stock/receipts" element={guard('STOCK_WRITE', <ReceiptPage />)} />
        <Route path="stock/purchase-requests" element={guard('STOCK_READ', <PurchaseRequestsPage />)} />
        <Route path="stock/alerts" element={guard('STOCK_READ', <StockAlertsPage />)} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}

/** Page visible avec au moins une des permissions (lecture de tout ou des siens). */
function AnyOf({ permissions, children }: { permissions: Permission[]; children: ReactNode }) {
  const { hasPermission } = useAuth()
  return hasPermission(...permissions) ? <>{children}</> : guard(permissions[0]!, children)
}
