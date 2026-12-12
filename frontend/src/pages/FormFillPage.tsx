import { useParams } from 'react-router-dom';
import SchemaFormRenderer from '../components/forms/SchemaFormRenderer';
import { useCreateRecord } from '../hooks/useCreateRecord';
import { useForm, useFormVersion } from '../hooks/useForms';

export default function FormFillPage() {
  const { id } = useParams();
  const form = useForm(id);
  const version = useFormVersion(id, form.data?.currentVersion);
  const createRecord = useCreateRecord(id || '');
  if (form.isLoading || version.isLoading) return <section className="welcome compact">Loading form...</section>;
  if (form.isError || version.isError || !version.data) return <section className="welcome compact"><p role="alert">Could not load this form.</p></section>;
  return <section className="welcome compact"><h1>{form.data?.name}</h1>{version.data.jsonSchema.description && <p>{version.data.jsonSchema.description}</p>}<SchemaFormRenderer schema={version.data.jsonSchema} onSubmit={payload => createRecord.mutate(payload)} />{createRecord.isPending && <p>Submitting...</p>}{createRecord.isError && <p role="alert">{createRecord.error.message}</p>}{createRecord.isSuccess && <p>Record accepted.</p>}</section>;
}
