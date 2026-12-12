export interface FormFieldSchema {
  type: 'object' | 'array' | 'string' | 'number' | 'integer' | 'boolean';
  title?: string;
  description?: string;
  format?: string;
  enum?: unknown[];
  'x-encrypted'?: boolean;
  properties?: Record<string, FormFieldSchema>;
  required?: string[];
}

export interface FormSchemaDocument {
  title?: string;
  description?: string;
  type: 'object';
  properties: Record<string, FormFieldSchema>;
  required?: string[];
}
