import { Outlet } from 'react-router-dom';

export default function Layout() {
  return (
    <main className="shell">
      <header className="topbar">
        <span className="brand-mark">F</span>
        <strong>Form-Builder</strong>
      </header>
      <Outlet />
    </main>
  );
}
