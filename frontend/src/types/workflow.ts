export interface WorkflowNode {
  id: string;
  type: 'action' | 'condition';
  label: string;
  config: Record<string, unknown>;
}

export interface WorkflowDefinition {
  id: string;
  key: string;
  name: string;
  enabled: boolean;
  definition: {
    steps: WorkflowNode[];
  };
}
