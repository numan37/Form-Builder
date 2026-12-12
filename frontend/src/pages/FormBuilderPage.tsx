import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import FieldPaletteEditor from '../components/forms/FieldPaletteEditor';
import SchemaPreview from '../components/forms/SchemaPreview';
import { useForm, useFormVersion, usePublishFormVersion } from '../hooks/useForms';
import type { FormFieldSchema, FormSchemaDocument } from '../types/formSchema';

export default function FormBuilderPage() {
  const { id } = useParams();
  const form = useForm(id);
  const currentVersion = useFormVersion(id, form.data?.currentVersion);
  const publish = usePublishFormVersion(id || '');
  const [schema, setSchema] = useState<FormSchemaDocument>({
    type: 'object', title: '', properties: {}, required: [],
  });

  useEffect(() => {
    if (currentVersion.data) setSchema(currentVersion.data.jsonSchema);
  }, [currentVersion.data]);

  if (form.isLoading || currentVersion.isLoading) return <section className="welcome compact">Loading form...</section>;
  if (form.isError) return <section className="welcome compact"><p role="alert">Could not load form.</p></section>;

  const addField = (field: { name: string; schema: FormFieldSchema }) => {
    setSchema(previous => ({
      ...previous,
      properties: { ...previous.properties, [field.name]: field.schema },
    }));
  };
  const removeField = (name: string) => setSchema(previous => {
    const properties = { ...previous.properties };
    delete properties[name];
    return { ...previous, properties, required: previous.required?.filter(field => field !== name) };
  });
  const publishCurrent = () => {
    if (id) publish.mutate({ jsonSchema: schema, uiSchema: {} });
  };

  return (
    <section className="welcome compact">
      <h1>Build {form.data?.name}</h1>
      {currentVersion.data && <p>Published version {currentVersion.data.version} loaded for editing.</p>}
      <FieldPaletteEditor onAdd={addField} />
      {Object.entries(schema.properties).map(([name, field]) => (
        <div className="filter-row" key={name}>
          <label>Field name <input value={name} onChange={event => {
            const nextName = event.target.value;
            setSchema(previous => {
              const properties = { ...previous.properties };
              delete properties[name];
              properties[nextName] = field;
              return {
                ...previous,
                properties,
                required: previous.required?.map(required => required === name ? nextName : required),
              };
            });
          }} /></label>
          <label>Title <input value={field.title || ''} onChange={event => setSchema(previous => ({
            ...previous,
            properties: { ...previous.properties, [name]: { ...field, title: event.target.value } },
          }))} /></label>
          <label><input type="checkbox" checked={schema.required?.includes(name) || false} onChange={event => setSchema(previous => ({
            ...previous,
            required: event.target.checked
              ? [...(previous.required || []), name]
              : previous.required?.filter(required => required !== name),
          }))} /> Required</label>
          <label><input type="checkbox" checked={Boolean(field['x-encrypted'])} onChange={event => setSchema(previous => ({
            ...previous,
            properties: { ...previous.properties, [name]: { ...field, 'x-encrypted': event.target.checked } },
          }))} /> Encrypt at rest</label>
          <button type="button" onClick={() => removeField(name)}>Remove</button>
        </div>
      ))}
      <SchemaPreview schema={schema} />
      <button type="button" disabled={publish.isPending} onClick={publishCurrent}>Publish version</button>
      {publish.isError && <p role="alert">{publish.error.message}</p>}
      {publish.isSuccess && <p>Version {publish.data.currentVersion} published.</p>}
    </section>
  );
}
