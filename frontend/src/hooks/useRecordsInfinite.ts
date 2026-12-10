import { useInfiniteQuery } from '@tanstack/react-query';
import { apiClient } from '../api/client';
import type { FilterDsl, RecordSummary } from '../api/types';

export function useRecordsInfinite(filter: FilterDsl = {}) {
  return useInfiniteQuery({
    queryKey: ['records', filter],
    queryFn: ({ pageParam }) => apiClient.post<{ items: RecordSummary[]; nextCursor?: string; hasMore: boolean }>(
      '/v1/records/query', { ...filter, cursor: pageParam }),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (lastPage) => lastPage.hasMore ? lastPage.nextCursor : undefined,
  });
}
