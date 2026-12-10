import type { RecordSummary } from '../../api/types';

export default function RecordsTable({ rows }: { rows: RecordSummary[] }) {
  return (
    <table className="records-table">
      <thead><tr><th>ID</th><th>Form</th><th>Status</th><th>Created</th></tr></thead>
      <tbody>{rows.map(row => <tr key={row.id}><td>{row.id}</td><td>{row.formId}</td><td>{row.status}</td><td>{row.createdAt}</td></tr>)}</tbody>
    </table>
  );
}
