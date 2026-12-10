import { useParams } from 'react-router-dom';
export default function RecordDetailPage() { const { id } = useParams(); return <section className="welcome compact"><h1>Record</h1><p>{id}</p></section>; }
