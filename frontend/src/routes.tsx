import { Routes, Route, Navigate } from 'react-router-dom';
import Layout from './components/common/Layout';
import FormsPage from './pages/FormsPage';
import FormBuilderPage from './pages/FormBuilderPage';
import FormFillPage from './pages/FormFillPage';
import RecordsPage from './pages/RecordsPage';
import RecordDetailPage from './pages/RecordDetailPage';
import WorkflowsPage from './pages/WorkflowsPage';
import SubscriptionsPage from './pages/SubscriptionsPage';
import SettingsPage from './pages/SettingsPage';
import AuditPage from './pages/AuditPage';
import { ProtectedRoute } from './auth/ProtectedRoute';

export default function routes() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<Navigate to="/forms" replace />} />
        <Route path="/forms" element={<ProtectedRoute><FormsPage /></ProtectedRoute>} />
        <Route path="/forms/:id/build" element={<ProtectedRoute><FormBuilderPage /></ProtectedRoute>} />
        <Route path="/forms/:id/fill" element={<ProtectedRoute><FormFillPage /></ProtectedRoute>} />
        <Route path="/records" element={<ProtectedRoute><RecordsPage /></ProtectedRoute>} />
        <Route path="/records/:id" element={<ProtectedRoute><RecordDetailPage /></ProtectedRoute>} />
        <Route path="/workflows" element={<ProtectedRoute><WorkflowsPage /></ProtectedRoute>} />
        <Route path="/subscriptions" element={<ProtectedRoute><SubscriptionsPage /></ProtectedRoute>} />
        <Route path="/settings" element={<ProtectedRoute><SettingsPage /></ProtectedRoute>} />
        <Route path="/audit" element={<ProtectedRoute><AuditPage /></ProtectedRoute>} />
      </Route>
    </Routes>
  );
}
