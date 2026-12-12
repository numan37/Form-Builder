import { z } from 'zod';

export const filterNodeSchema = z.object({
  field: z.string().min(1),
  op: z.enum(['eq', 'ne', 'gt', 'lt', 'in', 'contains', 'exists']),
  value: z.unknown().optional(),
});

export const filterDslSchema = z.object({
  and: z.array(filterNodeSchema).optional(),
  or: z.array(filterNodeSchema).optional(),
  sort: z.string().optional(),
  limit: z.number().int().min(1).max(200).optional(),
  cursor: z.string().optional(),
  formId: z.string().uuid().optional(),
});

export type FilterDsl = z.infer<typeof filterDslSchema>;
