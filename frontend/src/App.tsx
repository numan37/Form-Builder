import { useEffect } from 'react';
import { loadRuntimeConfig } from './api/runtimeConfig';
import AppRoutes from './routes';

export default function App() {
  useEffect(() => { loadRuntimeConfig(); }, []);
  return <AppRoutes />;
}
