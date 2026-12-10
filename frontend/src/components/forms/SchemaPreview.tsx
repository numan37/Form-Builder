export default function SchemaPreview({ schema }: { schema: unknown }) {
  return <pre className="schema-preview">{JSON.stringify(schema, null, 2)}</pre>;
}
