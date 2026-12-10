export default function SavedViewMenu({ views, onSelect }: { views: Array<{ id: string; name: string }>; onSelect: (id: string) => void }) {
  return (
    <select defaultValue="" onChange={event => onSelect(event.target.value)}>
      <option value="" disabled>Saved view</option>
      {views.map(view => <option key={view.id} value={view.id}>{view.name}</option>)}
    </select>
  );
}
