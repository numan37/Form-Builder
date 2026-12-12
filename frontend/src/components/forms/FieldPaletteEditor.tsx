import type { FormFieldSchema } from '../../types/formSchema';

export default function FieldPaletteEditor({ onAdd }: { onAdd: (field: { name: string; schema: FormFieldSchema }) => void }) {
  const addField = (name: string, schema: FormFieldSchema) =>
    onAdd({ name: `${name}_${Date.now()}`, schema });
  return (
    <aside className="palette">
      <h3>Fields</h3>
      <button type="button" onClick={() => addField('text', { type: 'string', title: 'Text field' })}>Text</button>
      <button type="button" onClick={() => addField('email', { type: 'string', format: 'email', title: 'Email' })}>Email</button>
      <button type="button" onClick={() => addField('date', { type: 'string', format: 'date', title: 'Date' })}>Date</button>
      <button type="button" onClick={() => addField('number', { type: 'number', title: 'Number field' })}>Number</button>
      <button type="button" onClick={() => addField('checkbox', { type: 'boolean', title: 'Checkbox' })}>Checkbox</button>
      <button type="button" onClick={() => addField('choice', { type: 'string', title: 'Choice', enum: ['Option 1', 'Option 2'] })}>Choice</button>
    </aside>
  );
}
