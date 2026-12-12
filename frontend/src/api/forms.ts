import { apiClient } from './client';
import type { FormDefinition } from './types';

export const formsApi = {
  list: () => apiClient.get<FormDefinition[]>('/v1/forms'),
  get: (id: string) => apiClient.get<FormDefinition>(`/v1/forms/${id}`),
  create: (key: string, name: string) =>
    apiClient.post<FormDefinition>('/v1/forms', { key, name }),
  publishVersion: (id: string, jsonSchema: unknown, uiSchema: unknown = {}) =>
    apiClient.post<FormDefinition>(`/v1/forms/${id}/versions`, { jsonSchema, uiSchema }),
};
