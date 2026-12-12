import { Outlet } from 'react-router-dom';
import { useAuth } from '../../auth/useAuth';

export default function Layout() {
  const auth = useAuth();
  return (
    <main className="shell">
      <header className="topbar">
        <span className="brand-mark">F</span>
        <strong>Form-Builder</strong>
        {auth.authenticated && <button type="button" onClick={() => void auth.logout()}>Sign out</button>}
      </header>
      <Outlet />
    </main>
  );
}
