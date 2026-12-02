import { Route, Routes } from 'react-router-dom'
import { RequireAuth, RequirePermission } from '@/auth/guards'
import { useAuth } from '@/auth/useAuth'
import { AppLayout } from '@/components/layout/AppLayout'
import { HomePage } from '@/pages/HomePage'
import { LoginPage } from '@/pages/LoginPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { UsersPage } from '@/pages/admin/UsersPage'
import { EquipmentDetailPage } from '@/pages/equipment/EquipmentDetailPage'
import { EquipmentFormPage } from '@/pages/equipment/EquipmentFormPage'
import { EquipmentListPage } from '@/pages/equipment/EquipmentListPage'
import { QrResolvePage } from '@/pages/equipment/QrResolvePage'
import type { Permission } from '@/lib/types'
import type { ReactNode } from 'react'

const guard = (permission: Permission, page: ReactNode) => (
  <RequirePermission permission={permission}>{page}</RequirePermission>
)

function Dashboard() {
  const { user } = useAuth()
  return <HomePage greetingName={user?.firstName} />
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        element={
          <RequireAuth>
            <AppLayout />
          </RequireAuth>
        }
      >
        <Route index element={<Dashboard />} />
        <Route
          path="admin/users"
          element={
            <RequirePermission permission="USER_MANAGE">
              <UsersPage />
            </RequirePermission>
          }
        />
        <Route path="equipment" element={guard('EQUIPMENT_READ', <EquipmentListPage />)} />
        <Route path="equipment/new" element={guard('EQUIPMENT_WRITE', <EquipmentFormPage />)} />
        <Route path="equipment/:id" element={guard('EQUIPMENT_READ', <EquipmentDetailPage />)} />
        <Route path="equipment/:id/edit" element={guard('EQUIPMENT_WRITE', <EquipmentFormPage />)} />
        {/* Cible des QR codes imprimés : http://PUBLIC_HOST:3000/q/<qrToken> */}
        <Route path="q/:token" element={guard('EQUIPMENT_READ', <QrResolvePage />)} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
