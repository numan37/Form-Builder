export interface FormDefinition {
  id: string;
  key: string;
  name: string;
  currentVersion: number;
  status: 'DRAFT' | 'PUBLISHED';
}

export interface RecordSummary {
  id: string;
  formId: string;
  status: string;
  title?: string;
  createdAt: string;
}

export interface FilterNode {
  field: string;
  op: 'eq' | 'ne' | 'gt' | 'lt' | 'in' | 'contains' | 'exists';
  value?: unknown;
}

export interface FilterDsl {
  and?: FilterNode[];
  or?: FilterNode[];
  sort?: string;
  limit?: number;
  cursor?: string;
}
