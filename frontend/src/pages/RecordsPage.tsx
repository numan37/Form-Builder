import { useRecordsInfinite } from '../hooks/useRecordsInfinite';
import RecordsTable from '../components/records/RecordsTable';

export default function RecordsPage() {
  const query = useRecordsInfinite();
  const rows = query.data?.pages.flatMap(page => page.items) || [];
  return <section className="welcome compact"><h1>Records</h1><RecordsTable rows={rows} />{query.hasNextPage && <button onClick={() => query.fetchNextPage()}>Load more</button>}</section>;
}
