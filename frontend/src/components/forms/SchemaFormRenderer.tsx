import type { FormSchemaDocument } from '../../types/formSchema';
import { useState } from 'react';

export default function SchemaFormRenderer({ schema, onSubmit }: {
  schema: FormSchemaDocument;
  onSubmit: (data: Record<string, unknown>) => void;
}) {
  const [error, setError] = useState('');
  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const data: Record<string, unknown> = {};
      Object.entries(schema.properties).forEach(([name, field]) => {
        const input = event.currentTarget.elements.namedItem(name);
        if (field.type === 'boolean' && input instanceof HTMLInputElement) {
          data[name] = input.checked;
          return;
        }
        const raw = form.get(name);
        if (raw === null || raw === '') return;
        if (field.type === 'number') data[name] = Number(raw);
        else if (field.type === 'integer') data[name] = Number.parseInt(String(raw), 10);
        else if (field.type === 'object' || field.type === 'array') data[name] = JSON.parse(String(raw));
        else data[name] = raw;
      });
      setError('');
      onSubmit(data);
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Invalid form value');
    }
  };
  return (
    <form onSubmit={handleSubmit} className="form-stack">
      {Object.entries(schema.properties).map(([name, field]) => (
        <label key={name}>{field.title || name}
          {field.enum ? <select name={name} required={schema.required?.includes(name)}>
            <option value="">Select...</option>
            {field.enum.map(option => <option key={String(option)} value={String(option)}>{String(option)}</option>)}
          </select> : field.type === 'boolean' ?
            <input name={name} type="checkbox" /> :
            field.type === 'object' || field.type === 'array' ?
              <textarea name={name} required={schema.required?.includes(name)} /> :
            <input name={name} required={schema.required?.includes(name)}
              type={field.type === 'number' || field.type === 'integer' ? 'number' : 'text'}
              step={field.type === 'integer' ? '1' : field.type === 'number' ? 'any' : undefined} />}
        </label>
      ))}
      {error && <p role="alert">{error}</p>}
      <button type="submit">Submit record</button>
    </form>
  );
}
