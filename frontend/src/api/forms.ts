import { apiClient } from './client';
import type { FormDefinition, FormVersion } from './types';

export const formsApi = {
  list: () => apiClient.get<FormDefinition[]>('/v1/forms'),
  get: (id: string) => apiClient.get<FormDefinition>(`/v1/forms/${id}`),
  getVersion: (id: string, version: number) =>
    apiClient.get<FormVersion>(`/v1/forms/${id}/versions/${version}`),
  create: (key: string, name: string) =>
    apiClient.post<FormDefinition>('/v1/forms', { key, name }),
  publishVersion: (id: string, jsonSchema: unknown, uiSchema: unknown = {}) =>
    apiClient.post<FormDefinition>(`/v1/forms/${id}/versions`, { jsonSchema, uiSchema }),
};
