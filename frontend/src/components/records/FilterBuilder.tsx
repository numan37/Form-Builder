import type { FilterDsl } from '../../types/filterDsl';

interface FilterField {
  name: string;
  title: string;
  type?: string;
}

export default function FilterBuilder({ value, fields, onChange }: {
  value: FilterDsl;
  fields: FilterField[];
  onChange: (value: FilterDsl) => void;
}) {
  const groups = [
    { key: 'and' as const, label: 'Match all (AND)' },
    { key: 'or' as const, label: 'Match any (OR)' },
  ];
  const addFilter = (group: 'and' | 'or') => onChange({
    ...value,
    [group]: [...(value[group] || []), { field: '', op: 'eq' }],
  });
  const updateFilter = (group: 'and' | 'or', index: number,
                        patch: Partial<NonNullable<FilterDsl['and']>[number]>) =>
    onChange({
      ...value,
      [group]: (value[group] || []).map((filter, itemIndex) =>
        itemIndex === index ? { ...filter, ...patch } : filter),
    });
  const removeFilter = (group: 'and' | 'or', index: number) =>
    onChange({ ...value, [group]: (value[group] || []).filter((_, itemIndex) => itemIndex !== index) });
  const selectedFieldType = (field: string) =>
    fields.find(item => `data.${item.name}` === field)?.type;
  const parseValue = (text: string, field: string, op: string): unknown => {
    const type = selectedFieldType(field);
    const parseItem = (item: string) => {
      if (!item.trim()) return undefined;
      if (type === 'number' || type === 'integer') return Number(item);
      if (type === 'boolean') return item.toLowerCase() === 'true';
      return item;
    };
    return op === 'in'
      ? text.split(',').map(item => item.trim()).filter(Boolean).map(parseItem)
      : parseItem(text);
  };

  return (
    <div className="filter-builder">
      {groups.map(group => <section key={group.key}>
        <h3>{group.label}</h3>
        {(value[group.key] || []).map((filter, index) => <div className="filter-row" key={`${group.key}-${index}`}>
          <select value={filter.field} onChange={event => updateFilter(group.key, index, {
            field: event.target.value,
            value: filter.op === 'in' ? [] : '',
          })}>
            <option value="">Choose field</option>
            <option value="status">Status</option>
            {fields.map(field => <option key={field.name} value={`data.${field.name}`}>{field.title}</option>)}
          </select>
          <select value={filter.op} onChange={event => updateFilter(group.key, index, {
            op: event.target.value as NonNullable<FilterDsl['and']>[number]['op'],
            value: event.target.value === 'exists' ? undefined : event.target.value === 'in' ? [] : '',
          })}>
            {['eq', 'ne', 'gt', 'lt', 'in', 'contains', 'exists'].map(op => <option key={op} value={op}>{op}</option>)}
          </select>
          {filter.op !== 'exists' && <input
            type={selectedFieldType(filter.field) === 'number' || selectedFieldType(filter.field) === 'integer' ? 'number' : 'text'}
            value={Array.isArray(filter.value) ? filter.value.join(', ') : String(filter.value ?? '')}
            onChange={event => updateFilter(group.key, index, {
              value: parseValue(event.target.value, filter.field, filter.op),
            })}
            placeholder={filter.op === 'in' ? 'Comma-separated values' : 'Value'}
          />}
          <button type="button" onClick={() => removeFilter(group.key, index)}>Remove</button>
        </div>)}
        <button type="button" onClick={() => addFilter(group.key)}>Add {group.key.toUpperCase()} filter</button>
      </section>)}
    </div>
  );
}
