import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '../api/client';
import type { FormDefinition, FormVersion } from '../api/types';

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

export function useForm(id: string | undefined) {
  return useQuery({
    queryKey: ['forms', id],
    queryFn: () => apiClient.get<FormDefinition>(`/v1/forms/${id}`),
    enabled: Boolean(id),
  });
}

export function useFormVersion(id: string | undefined, version: number | undefined) {
  return useQuery({
    queryKey: ['forms', id, 'versions', version],
    queryFn: () => apiClient.get<FormVersion>(`/v1/forms/${id}/versions/${version}`),
    enabled: Boolean(id) && Boolean(version),
  });
}

export function usePublishFormVersion(id: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (input: { jsonSchema: unknown; uiSchema?: unknown }) =>
      apiClient.post<FormDefinition>(`/v1/forms/${id}/versions`, input),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['forms', id] });
      queryClient.invalidateQueries({ queryKey: ['forms'] });
    },
  });
}
