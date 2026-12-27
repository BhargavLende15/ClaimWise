import { Navigate, Route, Routes } from 'react-router-dom'
import { AppLayout } from '@/layouts/AppLayout'
import { AnalyticsPage } from '@/pages/AnalyticsPage'
import { AuditLogsPage } from '@/pages/AuditLogsPage'
import { ClaimDetailsPage } from '@/pages/ClaimDetailsPage'
import { ClaimsPage } from '@/pages/ClaimsPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { FraudDashboardPage } from '@/pages/FraudDashboardPage'
import { LoginPage } from '@/pages/LoginPage'
import { NewClaimPage } from '@/pages/NewClaimPage'
import { NotificationsPage } from '@/pages/NotificationsPage'
import { PoliciesPage } from '@/pages/PoliciesPage'
import { PolicyDetailsPage } from '@/pages/PolicyDetailsPage'
import { RegisterPage } from '@/pages/RegisterPage'
import { UsersPage } from '@/pages/UsersPage'
import { WorkloadPage } from '@/pages/WorkloadPage'
import { GuestOnly, RequireAnyRole, RequireAuth, RequireRole } from '@/routes/guards'

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<GuestOnly><LoginPage /></GuestOnly>} />
      <Route path="/register" element={<GuestOnly><RegisterPage /></GuestOnly>} />
      <Route path="/app" element={<RequireAuth><AppLayout /></RequireAuth>}>
        <Route index element={<DashboardPage />} />
        <Route path="policies" element={<PoliciesPage />} />
        <Route path="policies/:id" element={<PolicyDetailsPage />} />
        <Route path="claims" element={<ClaimsPage />} />
        <Route path="claims/new" element={<RequireRole role="CUSTOMER"><NewClaimPage /></RequireRole>} />
        <Route path="claims/:id" element={<ClaimDetailsPage />} />
        <Route path="notifications" element={<NotificationsPage />} />
        <Route
          path="analytics"
          element={
            <RequireAnyRole roles={['CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN']}>
              <AnalyticsPage />
            </RequireAnyRole>
          }
        />
        <Route
          path="fraud"
          element={
            <RequireAnyRole roles={['CLAIM_OFFICER', 'INVESTIGATOR', 'ADMIN']}>
              <FraudDashboardPage />
            </RequireAnyRole>
          }
        />
        <Route
          path="workload"
          element={
            <RequireAnyRole roles={['CLAIM_OFFICER', 'ADMIN']}>
              <WorkloadPage />
            </RequireAnyRole>
          }
        />
        <Route
          path="audit-logs"
          element={
            <RequireAnyRole roles={['CLAIM_OFFICER', 'ADMIN']}>
              <AuditLogsPage />
            </RequireAnyRole>
          }
        />
        <Route path="users" element={<RequireRole role="ADMIN"><UsersPage /></RequireRole>} />
      </Route>
      <Route path="/" element={<Navigate to="/app" replace />} />
      <Route path="*" element={<Navigate to="/app" replace />} />
    </Routes>
  )
}
