import { apiClient } from './client';
import type { WorkflowDefinition as Workflow } from '../types/workflow';

export const workflowsApi = {
  list: () => apiClient.get<Workflow[]>('/v1/workflows'),
  get: (id: string) => apiClient.get<Workflow>(`/v1/workflows/${id}`),
  create: (key: string, name: string, definition: unknown) =>
    apiClient.post<Workflow>('/v1/workflows', { key, name, definition }),
  update: (id: string, key: string, name: string, definition: unknown) =>
    apiClient.put<Workflow>(`/v1/workflows/${id}`, { key, name, definition }),
  enable: (id: string) => apiClient.post<Workflow>(`/v1/workflows/${id}/enable`),
  disable: (id: string) => apiClient.post<Workflow>(`/v1/workflows/${id}/disable`),
  delete: (id: string) => apiClient.delete<void>(`/v1/workflows/${id}`),
};

export interface WorkflowApproval {
  workflowId: string;
  recordId: string;
  approver: string;
  status: string;
  createdAt: string;
}

export const workflowApprovalsApi = {
  list: () => apiClient.get<WorkflowApproval[]>('/v1/workflow-approvals'),
  decide: (workflowId: string, decision: 'APPROVED' | 'REJECTED') =>
    apiClient.post<void>(`/v1/workflow-approvals/${encodeURIComponent(workflowId)}/decision`, { decision }),
};
