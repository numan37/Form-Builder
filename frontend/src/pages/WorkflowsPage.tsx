import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { workflowApprovalsApi, workflowsApi } from '../api/workflows';
import type { WorkflowDefinition } from '../types/workflow';

export default function WorkflowsPage() {
  const queryClient = useQueryClient();
  const workflowsQuery = useQuery({ queryKey: ['workflows'], queryFn: workflowsApi.list });
  const approvalsQuery = useQuery({ queryKey: ['workflowApprovals'], queryFn: workflowApprovalsApi.list });
  const workflows = workflowsQuery.data || [];
  const [name, setName] = useState('');
  const [key, setKey] = useState('');
  const [definitionText, setDefinitionText] = useState('{\n  "steps": []\n}');
  const [editingId, setEditingId] = useState<string>();
  const [editorError, setEditorError] = useState('');
  const saveWorkflow = useMutation({
    mutationFn: async () => {
      const definition: unknown = JSON.parse(definitionText);
      return editingId
        ? workflowsApi.update(editingId, key, name, definition)
        : workflowsApi.create(key, name, definition);
    },
    onSuccess: () => {
      setName('');
      setKey('');
      setDefinitionText('{\n  "steps": []\n}');
      setEditingId(undefined);
      queryClient.invalidateQueries({ queryKey: ['workflows'] });
    },
    onError: error => setEditorError(error.message),
  });
  const setEnabled = useMutation({
    mutationFn: ({ id, enabled }: { id: string; enabled: boolean }) =>
      enabled ? workflowsApi.enable(id) : workflowsApi.disable(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['workflows'] }),
  });
  const decideApproval = useMutation({
    mutationFn: ({ id, decision }: { id: string; decision: 'APPROVED' | 'REJECTED' }) =>
      workflowApprovalsApi.decide(id, decision),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['workflowApprovals'] }),
  });

  const edit = (workflow: WorkflowDefinition) => {
    setEditingId(workflow.id);
    setName(workflow.name);
    setKey(workflow.key);
    setDefinitionText(JSON.stringify(workflow.definition, null, 2));
    setEditorError('');
  };

  return (
    <section className="welcome compact">
      <h1>Workflows</h1>
      <form className="form-stack" onSubmit={event => { event.preventDefault(); setEditorError(''); saveWorkflow.mutate(); }}>
        <input value={name} onChange={event => setName(event.target.value)} placeholder="Workflow name" required />
        <input value={key} onChange={event => setKey(event.target.value)} placeholder="Unique workflow key" required />
        <label>Workflow DSL (steps support conditions, waitSeconds, and status/webhook/email/approval actions)
          <textarea rows={14} value={definitionText} onChange={event => setDefinitionText(event.target.value)} required />
        </label>
        <div><button type="submit" disabled={saveWorkflow.isPending}>{editingId ? 'Save workflow' : 'Create workflow'}</button>{editingId && <button type="button" onClick={() => { setEditingId(undefined); setName(''); setKey(''); setEditorError(''); }}>Cancel</button>}</div>
      </form>
      {(editorError || saveWorkflow.isError) && <p role="alert">{editorError || saveWorkflow.error?.message || 'Unable to save workflow'}</p>}
      {workflowsQuery.isLoading && <p>Loading workflows...</p>}
      {workflowsQuery.isError && <p role="alert">{workflowsQuery.error.message}</p>}
      <div className="cards">{workflows.map(workflow => <article key={workflow.id}><h2>{workflow.name}</h2><p>{workflow.enabled ? 'Enabled' : 'Disabled'}</p><button type="button" onClick={() => edit(workflow)}>Edit DSL</button><button type="button" onClick={() => setEnabled.mutate({ id: workflow.id, enabled: !workflow.enabled })}>{workflow.enabled ? 'Disable' : 'Enable'}</button></article>)}</div>
      <h2>Pending approvals</h2>
      {approvalsQuery.isError && <p role="alert">{approvalsQuery.error.message}</p>}
      <div className="cards">{(approvalsQuery.data || []).map(approval => <article key={approval.workflowId}><h3>{approval.approver}</h3><p>Record {approval.recordId}</p><button type="button" onClick={() => decideApproval.mutate({ id: approval.workflowId, decision: 'APPROVED' })}>Approve</button><button type="button" onClick={() => decideApproval.mutate({ id: approval.workflowId, decision: 'REJECTED' })}>Reject</button></article>)}</div>
      {setEnabled.isError && <p role="alert">{setEnabled.error.message}</p>}
      {decideApproval.isError && <p role="alert">{decideApproval.error.message}</p>}
    </section>
  );
}
