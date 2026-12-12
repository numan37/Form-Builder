import type { FilterDsl } from '../../types/filterDsl';

export default function FilterRow({ filter, onRemove }: { filter: NonNullable<FilterDsl['and']>[number]; onRemove: () => void }) {
  return <div className="filter-row"><code>{filter.field} {filter.op}</code><button type="button" onClick={onRemove}>Remove</button></div>;
}
