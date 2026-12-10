export default function DataState({ loading, error, empty, children }: {
  loading?: boolean;
  error?: unknown;
  empty?: boolean;
  children: React.ReactNode;
}) {
  if (loading) return <div className="status">Loading...</div>;
  if (error) return <div className="status">Unable to load data.</div>;
  if (empty) return <div className="status">No records found.</div>;
  return <>{children}</>;
}
