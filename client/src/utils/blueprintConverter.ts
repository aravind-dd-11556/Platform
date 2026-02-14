// Blueprint Canvas ↔ Backend JSON Conversion Utilities

import { Node, Edge } from 'reactflow';
import { WorkflowStepJson } from '../types/blueprint';

/**
 * Convert React Flow nodes and edges to backend WorkflowStepJson format
 * Used when saving workflow to MetaWorkflow.stepsJson
 */
export const convertToBackend = (nodes: Node[], edges: Edge[]): WorkflowStepJson => {
  return {
    steps: nodes.map(node => ({
      id: node.id,
      type: node.data.type || node.type,
      name: node.data.label,
      config: node.data.config || {},
      position: node.position,
    })),
    connections: edges.map(edge => ({
      from: edge.source,
      to: edge.target,
      condition: edge.label as string | undefined,
    })),
  };
};

/**
 * Convert backend WorkflowStepJson to React Flow nodes and edges
 * Used when loading workflow from backend
 */
export const convertFromBackend = (
  stepsJson: WorkflowStepJson | string | null
): { nodes: Node[]; edges: Edge[] } => {
  // Handle null or empty input
  if (!stepsJson) {
    return { nodes: [], edges: [] };
  }

  // Parse if string
  let parsed: WorkflowStepJson;
  if (typeof stepsJson === 'string') {
    try {
      parsed = JSON.parse(stepsJson);
    } catch (error) {
      console.error('Failed to parse stepsJson:', error);
      return { nodes: [], edges: [] };
    }
  } else {
    parsed = stepsJson;
  }

  // Convert steps to nodes
  const nodes: Node[] = (parsed.steps || []).map((step, index) => ({
    id: step.id,
    type: step.type,
    data: {
      type: step.type,
      label: step.name,
      config: step.config || {},
    },
    // Use saved position if available, otherwise default layout
    position: step.position || { x: 100, y: 100 + index * 100 },
  }));

  // Convert connections to edges
  const edges: Edge[] = (parsed.connections || []).map((conn, index) => ({
    id: `e${index}-${conn.from}-${conn.to}`,
    source: conn.from,
    target: conn.to,
    label: conn.condition,
    type: 'smoothstep', // Use smooth step edges for better visual
  }));

  return { nodes, edges };
};

/**
 * Generate a unique node ID
 */
export const generateNodeId = (type: string): string => {
  return `${type.toLowerCase()}_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
};

/**
 * Clone a node with new ID
 */
export const cloneNode = (node: Node): Node => {
  return {
    ...node,
    id: generateNodeId(node.data.type),
    position: {
      x: node.position.x + 50,
      y: node.position.y + 50,
    },
  };
};

/**
 * Validate workflow structure before saving
 */
export const validateWorkflowStructure = (
  nodes: Node[],
  edges: Edge[]
): { valid: boolean; errors: string[] } => {
  const errors: string[] = [];

  // Check for at least one trigger
  const triggers = nodes.filter(n => n.data.type === 'TRIGGER');
  if (triggers.length === 0) {
    errors.push('Workflow must have at least one trigger node');
  }

  // Check for isolated nodes (except trigger)
  const connectedNodeIds = new Set<string>();
  edges.forEach(edge => {
    connectedNodeIds.add(edge.source);
    connectedNodeIds.add(edge.target);
  });

  nodes.forEach(node => {
    if (node.data.type !== 'TRIGGER' && !connectedNodeIds.has(node.id)) {
      errors.push(`Node "${node.data.label}" is not connected to the workflow`);
    }
  });

  // Check for unconfigured nodes
  nodes.forEach(node => {
    const config = node.data.config;
    if (!config || Object.keys(config).length === 0) {
      errors.push(`Node "${node.data.label}" is not configured`);
    }
  });

  return {
    valid: errors.length === 0,
    errors,
  };
};
