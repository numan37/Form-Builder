import type { ReactNode } from 'react';
import { Navigate } from 'react-router-dom';

export function ProtectedRoute({ children }: { children: ReactNode }) {
  const authenticated = Boolean(localStorage.getItem('oidc_access_token')) || import.meta.env.DEV;
  return authenticated ? <>{children}</> : <Navigate to="/" replace />;
}
