import { useParams } from 'react-router-dom';
import FieldPaletteEditor from '../components/forms/FieldPaletteEditor';
import SchemaPreview from '../components/forms/SchemaPreview';

export default function FormBuilderPage() {
  const { id } = useParams();
  return <section className="welcome compact"><h1>Form Builder</h1><p>Form: {id}</p><FieldPaletteEditor onAdd={() => undefined} /><SchemaPreview schema={{ type: 'object', properties: {} }} /></section>;
}
