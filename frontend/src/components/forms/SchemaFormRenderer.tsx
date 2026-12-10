import type { FormFieldSchema } from '../../types/formSchema';

export default function SchemaFormRenderer({ schema, onSubmit }: {
  schema: { properties: Record<string, FormFieldSchema>; required?: string[] };
  onSubmit: (data: Record<string, unknown>) => void;
}) {
  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const data = Object.fromEntries(Array.from(form.entries()));
    onSubmit(data);
  };
  return (
    <form onSubmit={handleSubmit} className="form-stack">
      {Object.entries(schema.properties).map(([name, field]) => (
        <label key={name}>{field.title || name}
          <input name={name} required={schema.required?.includes(name)} type={field.type === 'number' ? 'number' : 'text'} />
        </label>
      ))}
      <button type="submit">Submit record</button>
    </form>
  );
}
