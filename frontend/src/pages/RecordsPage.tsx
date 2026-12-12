import { useMemo, useState } from 'react';
import FilterBuilder from '../components/records/FilterBuilder';
import { useRecordsInfinite } from '../hooks/useRecordsInfinite';
import RecordsTable from '../components/records/RecordsTable';
import { useForms, useFormVersion } from '../hooks/useForms';
import { useCreateSavedView, useDeleteSavedView, useSavedViews } from '../hooks/useSavedViews';
import SavedViewMenu from '../components/records/SavedViewMenu';
import type { FilterDsl } from '../types/filterDsl';
import type { FormFieldSchema } from '../types/formSchema';

export default function RecordsPage() {
  const [filter, setFilter] = useState<FilterDsl>({ limit: 50 });
  const [viewName, setViewName] = useState('');
  const forms = useForms();
  const savedViews = useSavedViews();
  const createView = useCreateSavedView();
  const deleteView = useDeleteSavedView();
  const formVersion = useFormVersion(filter.formId, forms.data?.find(form => form.id === filter.formId)?.currentVersion);
  const query = useRecordsInfinite(filter);
  const rows = query.data?.pages.flatMap(page => page.items) || [];
  const fields = useMemo(() => {
    const result: Array<{ name: string; title: string }> = [];
    const collect = (properties: Record<string, FormFieldSchema>, prefix = '') => {
      Object.entries(properties || {}).forEach(([name, schema]) => {
        const path = prefix ? `${prefix}.${name}` : name;
        if (schema['x-encrypted']) return;
        result.push({ name: path, title: schema.title || path });
        if (schema.properties) collect(schema.properties, path);
      });
    };
    if (formVersion.data?.jsonSchema.properties) {
      collect(formVersion.data.jsonSchema.properties);
    }
    return result;
  }, [formVersion.data]);

  const selectView = (id: string) => {
    const selected = savedViews.data?.find(view => view.id === id);
    if (selected) setFilter(selected.filterDsl as FilterDsl);
  };
  const saveView = async () => {
    if (!viewName.trim()) return;
    await createView.mutateAsync({ name: viewName, filterDsl: filter });
    setViewName('');
  };

  return <section className="welcome compact">
    <h1>Records</h1>
    <div className="filter-row">
      <label>Form
        <select value={filter.formId || ''} onChange={event => setFilter({ ...filter, formId: event.target.value || undefined, cursor: undefined })}>
          <option value="">All forms</option>
          {(forms.data || []).map(form => <option key={form.id} value={form.id}>{form.name}</option>)}
        </select>
      </label>
      <SavedViewMenu views={savedViews.data || []} onSelect={selectView} onDelete={id => deleteView.mutate(id)} />
    </div>
    <FilterBuilder value={filter} fields={fields} onChange={next => setFilter({ ...next, cursor: undefined })} />
    <div className="filter-row">
      <input value={viewName} onChange={event => setViewName(event.target.value)} placeholder="Saved view name" />
      <button type="button" disabled={!viewName.trim() || createView.isPending} onClick={saveView}>Save view</button>
      <button type="button" onClick={() => setFilter({ limit: 50 })}>Clear filters</button>
    </div>
    {query.isLoading ? <p>Loading records...</p> : null}
    {query.isError && <p role="alert">{query.error.message}</p>}
    <RecordsTable rows={rows} />
    {query.hasNextPage && <button disabled={query.isFetchingNextPage} onClick={() => query.fetchNextPage()}>Load more</button>}
  </section>;
}
