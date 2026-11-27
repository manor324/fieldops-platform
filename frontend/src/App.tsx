import type { ReactNode } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import type { Role } from './api/types';
import { AuthProvider, useAuth } from './app/AuthContext';
import { AppLayout } from './components/AppLayout';
import { LoadingState } from './components/States';
import { LoginPage } from './features/auth/LoginPage';
import { DashboardPage } from './features/dashboard/DashboardPage';
import { MembersPage } from './features/members/MembersPage';
import { ProfilePage } from './features/profile/ProfilePage';
import { OrganisationSettingsPage } from './features/settings/OrganisationSettingsPage';
import { WorkOrderCreatePage } from './features/workorders/WorkOrderCreatePage';
import { WorkOrderDetailPage } from './features/workorders/WorkOrderDetailPage';
import { WorkOrderEditPage } from './features/workorders/WorkOrderEditPage';
import { WorkOrderListPage } from './features/workorders/WorkOrderListPage';

function ProtectedRoute({
  children,
  roles,
}: {
  children: ReactNode;
  roles?: Role[];
}) {
  const { user, loading } = useAuth();

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <LoadingState label="Checking session..." />
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (roles && !roles.includes(user.role)) {
    return <Navigate to={user.role === 'STAFF' ? '/work-orders' : '/dashboard'} replace />;
  }

  return <AppLayout>{children}</AppLayout>;
}

function HomeRedirect() {
  const { user, loading } = useAuth();
  if (loading) return <LoadingState label="Loading..." />;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === 'STAFF' ? '/work-orders' : '/dashboard'} replace />;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<HomeRedirect />} />

          <Route
            path="/dashboard"
            element={
              <ProtectedRoute roles={['ADMIN', 'MANAGER']}>
                <DashboardPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/work-orders"
            element={
              <ProtectedRoute>
                <WorkOrderListPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/work-orders/new"
            element={
              <ProtectedRoute roles={['ADMIN', 'MANAGER']}>
                <WorkOrderCreatePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/work-orders/:id"
            element={
              <ProtectedRoute>
                <WorkOrderDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/work-orders/:id/edit"
            element={
              <ProtectedRoute roles={['ADMIN', 'MANAGER']}>
                <WorkOrderEditPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/members"
            element={
              <ProtectedRoute roles={['ADMIN']}>
                <MembersPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/settings"
            element={
              <ProtectedRoute roles={['ADMIN']}>
                <OrganisationSettingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/profile"
            element={
              <ProtectedRoute>
                <ProfilePage />
              </ProtectedRoute>
            }
          />
          <Route path="*" element={<HomeRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
