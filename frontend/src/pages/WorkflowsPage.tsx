import { useEffect, useState } from 'react';
import { workflowsApi } from '../api/workflows';
import type { WorkflowDefinition } from '../types/workflow';

export default function WorkflowsPage() {
  const [workflows, setWorkflows] = useState<WorkflowDefinition[]>([]);
  const [name, setName] = useState('');

  const refresh = () => workflowsApi.list().then(setWorkflows).catch(() => setWorkflows([]));
  useEffect(() => { refresh(); }, []);

  const create = async () => {
    const key = name.trim().toLowerCase().replace(/[^a-z0-9]+/g, '-');
    if (!key) return;
    await workflowsApi.create(key, name, { steps: [] });
    setName('');
    refresh();
  };

  return (
    <section className="welcome compact">
      <h1>Workflows</h1>
      <div className="form-stack"><input value={name} onChange={event => setName(event.target.value)} placeholder="Workflow name" /><button type="button" onClick={create}>Create workflow</button></div>
      <div className="cards">{workflows.map(workflow => <article key={workflow.id}><h2>{workflow.name}</h2><p>{workflow.enabled ? 'Enabled' : 'Disabled'}</p><button type="button" onClick={() => (workflow.enabled ? workflowsApi.disable(workflow.id) : workflowsApi.enable(workflow.id)).then(refresh)}>{workflow.enabled ? 'Disable' : 'Enable'}</button></article>)}</div>
    </section>
  );
}
