import { useParams } from 'react-router-dom';
import SchemaFormRenderer from '../components/forms/SchemaFormRenderer';
import { useCreateRecord } from '../hooks/useCreateRecord';

export default function FormFillPage() {
  const { id } = useParams();
  const schema = { type: 'object' as const, properties: { title: { type: 'string' as const, title: 'Title' } } };
  const createRecord = useCreateRecord(id || '');
  return <section className="welcome compact"><h1>Submit form</h1><p>Form: {id}</p><SchemaFormRenderer schema={schema} onSubmit={payload => createRecord.mutate(payload)} />{createRecord.isSuccess && <p>Record submitted.</p>}</section>;
}
