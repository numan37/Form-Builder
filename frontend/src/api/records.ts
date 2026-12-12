import { apiClient } from './client';
import type { FilterDsl, RecordSummary } from './types';

export const recordsApi = {
  create: (formId: string, payload: unknown, idempotencyKey = crypto.randomUUID()) =>
    apiClient.post<{ recordId: string; status: string }>(
      `/v1/forms/${formId}/records`, payload,
      { headers: { 'Idempotency-Key': idempotencyKey } }),
  list: (limit = 50, cursor?: string) =>
    apiClient.get<RecordSummary[]>(`/v1/records?limit=${limit}${cursor ? `&cursor=${cursor}` : ''}`),
  get: (id: string) => apiClient.get<RecordSummary>(`/v1/records/${id}`),
  query: (filter: FilterDsl) =>
    apiClient.post<{ items: RecordSummary[]; nextCursor?: string; hasMore: boolean }>(
      '/v1/records/query', filter),
};
