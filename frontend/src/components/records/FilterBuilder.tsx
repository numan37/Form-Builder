import type { FilterDsl } from '../../types/filterDsl';

interface FilterField {
  name: string;
  title: string;
}

export default function FilterBuilder({ value, fields, onChange }: {
  value: FilterDsl;
  fields: FilterField[];
  onChange: (value: FilterDsl) => void;
}) {
  const filters = value.and || [];
  const addFilter = () => onChange({
    ...value,
    and: [...filters, { field: 'status', op: 'eq', value: 'RECEIVED' }],
  });
  const updateFilter = (index: number, patch: Partial<NonNullable<FilterDsl['and']>[number]>) =>
    onChange({ ...value, and: filters.map((filter, itemIndex) => itemIndex === index ? { ...filter, ...patch } : filter) });
  const removeFilter = (index: number) =>
    onChange({ ...value, and: filters.filter((_, itemIndex) => itemIndex !== index) });

  return (
    <div className="filter-builder">
      {filters.map((filter, index) => <div className="filter-row" key={`${index}-${filter.field}`}>
        <select value={filter.field} onChange={event => updateFilter(index, { field: event.target.value })}>
          <option value="status">Status</option>
          {fields.map(field => <option key={field.name} value={`data.${field.name}`}>{field.title}</option>)}
        </select>
        <select value={filter.op} onChange={event => updateFilter(index, { op: event.target.value as NonNullable<FilterDsl['and']>[number]['op'] })}>
          {['eq', 'ne', 'gt', 'lt', 'contains', 'exists'].map(op => <option key={op} value={op}>{op}</option>)}
        </select>
        {filter.op !== 'exists' && <input value={String(filter.value ?? '')} onChange={event => updateFilter(index, { value: event.target.value })} placeholder="Value" />}
        <button type="button" onClick={() => removeFilter(index)}>Remove</button>
      </div>)}
      <button type="button" onClick={addFilter}>Add filter</button>
    </div>
  );
}
