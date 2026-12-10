import { useMutation, useQueryClient } from '@tanstack/react-query';
import { apiClient } from '../api/client';

export function useCreateRecord(formId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: unknown) => apiClient.post(`/v1/forms/${formId}/records`, payload),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['records'] }),
  });
}
