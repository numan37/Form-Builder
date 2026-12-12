import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { subscriptionsApi } from '../api/subscriptions';

export function useSubscriptions() {
  return useQuery({ queryKey: ['subscriptions'], queryFn: subscriptionsApi.list });
}

export function useCreateSubscription() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: subscriptionsApi.create,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['subscriptions'] }),
  });
}

export function useTestSubscription() {
  return useMutation({ mutationFn: subscriptionsApi.test });
}
