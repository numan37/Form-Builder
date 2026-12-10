import { useForms } from '../hooks/useForms';
import { Link } from 'react-router-dom';

export default function FormsPage() {
  const { data = [], isLoading } = useForms();
  return <section className="welcome compact"><h1>Forms</h1>{isLoading ? 'Loading...' : <div className="cards">{data.map(form => <article key={form.id}><h2>{form.name}</h2><p>{form.status}</p><Link to={`/forms/${form.id}/build`}>Edit</Link>{' | '}<Link to={`/forms/${form.id}/fill`}>Fill</Link></article>)}</div>}</section>;
}
