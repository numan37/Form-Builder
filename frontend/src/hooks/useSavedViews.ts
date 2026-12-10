import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '../api/client';
import type { SavedView } from '../api/subscriptions';

export function useSavedViews() {
  return useQuery({ queryKey: ['savedViews'], queryFn: () => apiClient.get<SavedView[]>('/v1/saved-views') });
}

export function useCreateSavedView() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (view: { name: string; filterDsl: unknown }) => apiClient.post<SavedView>('/v1/saved-views', view),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['savedViews'] }),
  });
}
