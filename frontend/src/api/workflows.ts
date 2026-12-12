import { apiClient } from './client';
import type { WorkflowDefinition as Workflow } from '../types/workflow';

export const workflowsApi = {
  list: () => apiClient.get<Workflow[]>('/v1/workflows'),
  get: (id: string) => apiClient.get<Workflow>(`/v1/workflows/${id}`),
  create: (key: string, name: string, definition: unknown) =>
    apiClient.post<Workflow>('/v1/workflows', { key, name, definition }),
  enable: (id: string) => apiClient.post<Workflow>(`/v1/workflows/${id}/enable`),
  disable: (id: string) => apiClient.post<Workflow>(`/v1/workflows/${id}/disable`),
  delete: (id: string) => apiClient.delete<void>(`/v1/workflows/${id}`),
};
