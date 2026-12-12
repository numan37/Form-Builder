import type { ReactNode } from 'react';
import { useAuthContext } from './AuthProvider';

export function ProtectedRoute({ children }: { children: ReactNode }) {
  const auth = useAuthContext();
  if (auth.loading) return <p>Loading authentication...</p>;
  if (!auth.authenticated) return <section className="welcome compact">
    <h1>Sign in required</h1>
    {auth.error && <p role="alert">{auth.error}</p>}
    <button type="button" onClick={() => void auth.login().catch(error => window.alert(error.message))}>Sign in</button>
  </section>;
  return <>{children}</>;
}
