import type { FilterDsl } from '../../types/filterDsl';

export default function FilterBuilder({ value, onChange }: { value: FilterDsl; onChange: (value: FilterDsl) => void }) {
  return (
    <div className="filter-builder">
      <button type="button" onClick={() => onChange({ ...value, and: [...(value.and || []), { field: 'status', op: 'eq', value: 'RECEIVED' }] })}>Add status filter</button>
    </div>
  );
}
