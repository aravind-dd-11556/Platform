// Blueprint Visual Workflow Designer Types

// Node types in visual canvas
export type BlueprintNodeType =
  | 'TRIGGER'        // Start point (entity event, schedule, webhook)
  | 'ACTION'         // Perform operation (create/update record, email, API call)
  | 'CONDITION'      // If/else branching
  | 'WAIT'          // Delay execution
  | 'APPROVAL'      // Human approval step
  | 'LOOP'          // Iterate over records
  | 'SUBFLOW';      // Call another workflow

export interface BlueprintNode {
  id: string;
  type: BlueprintNodeType;
  label: string;
  config: Record<string, any>; // Node-specific configuration
  position?: { x: number; y: number }; // Canvas position (React Flow)
}

export interface BlueprintEdge {
  id: string;
  source: string; // source node ID
  target: string; // target node ID
  label?: string; // Condition label (e.g., "If true")
}

export interface BlueprintWorkflow {
  nodes: BlueprintNode[];
  edges: BlueprintEdge[];
  variables: Record<string, any>; // Workflow-scoped variables
}

// Backend storage format (MetaWorkflow.stepsJson)
export interface WorkflowStepJson {
  steps: Array<{
    id: string;
    type: string;
    name: string;
    config: Record<string, any>;
    position?: { x: number; y: number };
  }>;
  connections: Array<{
    from: string;
    to: string;
    condition?: string;
  }>;
}

// Trigger configuration types
export interface TriggerConfig {
  triggerType: 'RECORD_CREATED' | 'RECORD_UPDATED' | 'RECORD_DELETED' | 'SCHEDULED' | 'WEBHOOK';
  entityId?: number;
  entityName?: string;
  schedule?: string; // cron expression for scheduled triggers
  webhookUrl?: string;
}

// Action configuration types
export interface ActionConfig {
  actionType: 'CREATE_RECORD' | 'UPDATE_RECORD' | 'DELETE_RECORD' | 'SEND_EMAIL' | 'API_CALL' | 'GENERATE_DOCUMENT';
  entityId?: number;
  entityName?: string;
  fieldMappings?: Record<string, any>;
  emailTemplate?: string;
  apiUrl?: string;
  apiMethod?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  documentTemplateId?: number;
}

// Condition configuration types
export interface ConditionConfig {
  operator: 'equals' | 'notEquals' | 'greaterThan' | 'lessThan' | 'contains' | 'startsWith' | 'endsWith';
  leftValue: string;
  rightValue: string;
  trueLabel?: string;
  falseLabel?: string;
}

// Wait configuration types
export interface WaitConfig {
  waitType: 'DURATION' | 'UNTIL_DATE' | 'UNTIL_CONDITION';
  duration?: number; // in seconds
  durationUnit?: 'SECONDS' | 'MINUTES' | 'HOURS' | 'DAYS';
  untilDate?: string; // ISO date string
  condition?: string; // expression to wait for
}

// Approval configuration types
export interface ApprovalConfig {
  approverType: 'USER' | 'ROLE' | 'FIELD';
  approverId?: number;
  approverFieldName?: string; // field containing approver ID
  message?: string;
  requireComment?: boolean;
}

// Loop configuration types
export interface LoopConfig {
  loopType: 'QUERY_RECORDS' | 'ARRAY_FIELD' | 'FIXED_COUNT';
  entityId?: number;
  query?: string; // OQL query or filter
  arrayFieldName?: string;
  count?: number;
  loopVariable?: string; // variable name for current item
}

// Subflow configuration types
export interface SubflowConfig {
  workflowId: number;
  workflowName?: string;
  inputMappings?: Record<string, any>; // map parent variables to subflow variables
  outputMappings?: Record<string, any>; // map subflow outputs back to parent
}
