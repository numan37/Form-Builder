import { apiClient } from './client';
import type { SavedView } from './subscriptions';

export const viewsApi = {
  list: () => apiClient.get<SavedView[]>('/v1/saved-views'),
  create: (name: string, filterDsl: unknown) =>
    apiClient.post<SavedView>('/v1/saved-views', { name, filterDsl }),
  delete: (id: string) => apiClient.delete<void>(`/v1/saved-views/${id}`),
};
