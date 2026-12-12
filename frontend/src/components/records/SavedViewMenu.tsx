export default function SavedViewMenu({ views, onSelect, onDelete }: {
  views: Array<{ id: string; name: string }>;
  onSelect: (id: string) => void;
  onDelete: (id: string) => void;
}) {
  return (
    <div className="saved-view-menu">
      <select defaultValue="" onChange={event => onSelect(event.target.value)}>
        <option value="" disabled>Saved view</option>
        {views.map(view => <option key={view.id} value={view.id}>{view.name}</option>)}
      </select>
      {views.map(view => <button key={view.id} type="button" onClick={() => onDelete(view.id)} aria-label={`Delete ${view.name}`}>Delete {view.name}</button>)}
    </div>
  );
}
