import { useForms } from '../hooks/useForms';
import { Link, useNavigate } from 'react-router-dom';
import { useState } from 'react';
import { useCreateForm } from '../hooks/useForms';

export default function FormsPage() {
  const { data = [], isLoading, isError, error } = useForms();
  const [name, setName] = useState('');
  const createForm = useCreateForm();
  const navigate = useNavigate();

  const create = async () => {
    const key = name.trim().toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
    const form = await createForm.mutateAsync({ key, name });
    navigate(`/forms/${form.id}/build`);
  };
  return <section className="welcome compact"><h1>Forms</h1>
    <div className="form-stack"><input value={name} onChange={event => setName(event.target.value)} placeholder="New form name" /><button type="button" disabled={!name.trim() || createForm.isPending} onClick={create}>Create form</button></div>
    {createForm.isError && <p role="alert">{createForm.error.message}</p>}
    {isError && <p role="alert">{error.message}</p>}
    {isLoading ? 'Loading...' : <div className="cards">{data.map(form => <article key={form.id}><h2>{form.name}</h2><p>{form.status}</p><Link to={`/forms/${form.id}/build`}>Edit</Link>{' | '}<Link to={`/forms/${form.id}/fill`}>Fill</Link></article>)}</div>}</section>;
}
