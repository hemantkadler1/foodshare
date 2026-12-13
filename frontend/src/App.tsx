import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider, useAuth } from './app/AuthContext';
import { LoginPage } from './modules/auth/LoginPage';
import { StudentPortal } from './modules/student/StudentPortal';
import { WardenPortal } from './modules/warden/WardenPortal';
import { CanteenPortal } from './modules/canteen/CanteenPortal';
import { OrganisationPortal } from './modules/organisation/OrganisationPortal';
import { AdminPortal } from './modules/admin/AdminPortal';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

const RoleRouter: React.FC = () => {
  const { user, isLoading, hasRole } = useAuth();

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-brand-600 border-t-transparent" />
      </div>
    );
  }

  if (!user) {
    return <LoginPage />;
  }

  if (hasRole('ROLE_SUPER_ADMIN')) return <AdminPortal />;
  if (hasRole('ROLE_CANTEEN_MANAGER')) return <CanteenPortal />;
  if (hasRole('ROLE_WARDEN')) return <WardenPortal />;
  if (hasRole('ROLE_ORGANISATION')) return <OrganisationPortal />;
  if (hasRole('ROLE_STUDENT')) return <StudentPortal />;

  return <LoginPage />;
};

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<RoleRouter />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
