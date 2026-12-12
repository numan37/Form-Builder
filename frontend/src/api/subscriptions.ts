import { apiClient } from './client';

export interface SavedView {
  id: string;
  userId: string;
  name: string;
  filterDsl: unknown;
  createdAt: string;
}

export interface Subscription {
  id: string;
  targetUrl: string;
  secret: string;
  eventTypes: unknown;
  fieldAllowlist: unknown;
  active: boolean;
}

export const subscriptionsApi = {
  list: () => apiClient.get<Subscription[]>('/v1/subscriptions'),
  create: (subscription: {
    targetUrl: string;
    secret: string;
    eventTypes: unknown[];
    fieldAllowlist: unknown[];
  }) => apiClient.post<Subscription>('/v1/subscriptions', subscription),
  test: (id: string) => apiClient.post<void>(`/v1/subscriptions/${id}/test`),
  delete: (id: string) => apiClient.delete<void>(`/v1/subscriptions/${id}`),
};
