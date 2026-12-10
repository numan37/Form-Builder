import type { FormFieldSchema } from '../../types/formSchema';

export default function FieldPaletteEditor({ onAdd }: { onAdd: (field: { name: string; schema: FormFieldSchema }) => void }) {
  const addText = () => onAdd({ name: `field_${Date.now()}`, schema: { type: 'string', title: 'Text field' } });
  return (
    <aside className="palette">
      <h3>Fields</h3>
      <button type="button" onClick={addText}>Text</button>
      <button type="button" onClick={() => onAdd({ name: `number_${Date.now()}`, schema: { type: 'number', title: 'Number field' } })}>Number</button>
    </aside>
  );
}
