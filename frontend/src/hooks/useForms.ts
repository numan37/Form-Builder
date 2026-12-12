import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '../api/client';
import type { FormDefinition } from '../api/types';

export function useForms() {
  return useQuery({ queryKey: ['forms'], queryFn: () => apiClient.get<FormDefinition[]>('/v1/forms') });
}

export function useCreateForm() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (form: { key: string; name: string }) => apiClient.post<FormDefinition>('/v1/forms', form),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['forms'] }),
  });
}
