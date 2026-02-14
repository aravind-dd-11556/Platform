import { Node, Edge } from 'reactflow';

export interface ValidationResult {
  valid: boolean;
  errors: string[];
  warnings: string[];
}

/**
 * Validates the workflow structure to ensure it's executable
 */
export const validateWorkflowStructure = (
  nodes: Node[],
  edges: Edge[]
): ValidationResult => {
  const errors: string[] = [];
  const warnings: string[] = [];

  // Rule 1: Must have at least one TRIGGER node
  const triggerNodes = nodes.filter((n) => n.type === 'TRIGGER');
  if (triggerNodes.length === 0) {
    errors.push('Workflow must have at least one trigger node');
  }
  if (triggerNodes.length > 1) {
    warnings.push('Multiple trigger nodes detected - only the first will be used');
  }

  // Rule 2: All non-trigger nodes must be reachable from trigger
  if (triggerNodes.length > 0 && nodes.length > 1) {
    const reachableNodes = getReachableNodes(triggerNodes[0].id, edges);
    const unreachableNodes = nodes.filter(
      (node) => node.type !== 'TRIGGER' && !reachableNodes.has(node.id)
    );

    unreachableNodes.forEach((node) => {
      errors.push(`Node "${node.data.label || node.id}" is not connected to the workflow`);
    });
  }

  // Rule 3: No circular dependencies (infinite loops)
  if (hasCycle(nodes, edges)) {
    errors.push('Workflow contains circular dependencies which would cause infinite loops');
  }

  // Rule 4: All nodes must be configured
  nodes.forEach((node) => {
    if (!isNodeConfigured(node)) {
      warnings.push(`Node "${node.data.label || node.id}" is not fully configured`);
    }
  });

  // Rule 5: CONDITION nodes must have exactly 2 outgoing edges (true/false branches)
  const conditionNodes = nodes.filter((n) => n.type === 'CONDITION');
  conditionNodes.forEach((node) => {
    const outgoingEdges = edges.filter((e) => e.source === node.id);
    if (outgoingEdges.length === 0) {
      errors.push(`Condition node "${node.data.label || node.id}" has no branches`);
    } else if (outgoingEdges.length === 1) {
      warnings.push(`Condition node "${node.data.label || node.id}" has only one branch`);
    } else if (outgoingEdges.length > 2) {
      warnings.push(
        `Condition node "${node.data.label || node.id}" has more than 2 branches - only first 2 will be used`
      );
    }
  });

  // Rule 6: LOOP nodes must have at least one outgoing edge (loop body)
  const loopNodes = nodes.filter((n) => n.type === 'LOOP');
  loopNodes.forEach((node) => {
    const outgoingEdges = edges.filter((e) => e.source === node.id);
    if (outgoingEdges.length === 0) {
      errors.push(`Loop node "${node.data.label || node.id}" has no loop body`);
    }
  });

  // Rule 7: SUBFLOW nodes must reference a valid workflow
  const subflowNodes = nodes.filter((n) => n.type === 'SUBFLOW');
  subflowNodes.forEach((node) => {
    if (!node.data.config?.workflowId) {
      errors.push(`Subflow node "${node.data.label || node.id}" does not reference a workflow`);
    }
  });

  // Rule 8: ACTION nodes should have configuration
  const actionNodes = nodes.filter((n) => n.type === 'ACTION');
  actionNodes.forEach((node) => {
    if (!node.data.config?.actionType) {
      errors.push(`Action node "${node.data.label || node.id}" has no action type configured`);
    }
  });

  // Rule 9: Orphaned edges (edges pointing to non-existent nodes)
  const nodeIds = new Set(nodes.map((n) => n.id));
  edges.forEach((edge) => {
    if (!nodeIds.has(edge.source)) {
      errors.push(`Edge ${edge.id} has invalid source node`);
    }
    if (!nodeIds.has(edge.target)) {
      errors.push(`Edge ${edge.id} has invalid target node`);
    }
  });

  // Rule 10: Warn if workflow has no end nodes (nodes with no outgoing edges)
  const nodesWithOutgoingEdges = new Set(edges.map((e) => e.source));
  const endNodes = nodes.filter(
    (node) => node.type !== 'TRIGGER' && !nodesWithOutgoingEdges.has(node.id)
  );
  if (endNodes.length === 0 && nodes.length > 1) {
    warnings.push('Workflow has no end nodes - it may run indefinitely');
  }

  return {
    valid: errors.length === 0,
    errors,
    warnings,
  };
};

/**
 * Get all nodes reachable from a starting node
 */
function getReachableNodes(startNodeId: string, edges: Edge[]): Set<string> {
  const reachable = new Set<string>();
  const queue = [startNodeId];

  while (queue.length > 0) {
    const currentNodeId = queue.shift()!;
    reachable.add(currentNodeId);

    // Find all edges from current node
    const outgoingEdges = edges.filter((e) => e.source === currentNodeId);
    outgoingEdges.forEach((edge) => {
      if (!reachable.has(edge.target)) {
        queue.push(edge.target);
      }
    });
  }

  return reachable;
}

/**
 * Detect cycles in the workflow graph using DFS
 */
function hasCycle(nodes: Node[], edges: Edge[]): boolean {
  const visited = new Set<string>();
  const recursionStack = new Set<string>();

  const dfs = (nodeId: string): boolean => {
    visited.add(nodeId);
    recursionStack.add(nodeId);

    // Find all edges from this node
    const outgoingEdges = edges.filter((e) => e.source === nodeId);

    for (const edge of outgoingEdges) {
      const targetId = edge.target;

      // If target not visited, recurse
      if (!visited.has(targetId)) {
        if (dfs(targetId)) {
          return true;
        }
      }
      // If target is in recursion stack, we found a cycle
      else if (recursionStack.has(targetId)) {
        return true;
      }
    }

    recursionStack.delete(nodeId);
    return false;
  };

  // Check for cycles starting from each node
  for (const node of nodes) {
    if (!visited.has(node.id)) {
      if (dfs(node.id)) {
        return true;
      }
    }
  }

  return false;
}

/**
 * Check if a node is properly configured
 */
function isNodeConfigured(node: Node): boolean {
  const config = node.data.config;

  if (!config || Object.keys(config).length === 0) {
    return false;
  }

  switch (node.type) {
    case 'TRIGGER':
      return !!config.triggerType;

    case 'ACTION':
      return !!config.actionType;

    case 'CONDITION':
      return !!config.operator && !!config.leftValue;

    case 'WAIT':
      return !!config.waitType;

    case 'APPROVAL':
      return !!config.approverType;

    case 'LOOP':
      return !!config.loopType;

    case 'SUBFLOW':
      return !!config.workflowId;

    default:
      return true;
  }
}

/**
 * Get node statistics for workflow
 */
export const getWorkflowStats = (nodes: Node[], edges: Edge[]) => {
  const stats = {
    totalNodes: nodes.length,
    totalEdges: edges.length,
    nodesByType: {} as Record<string, number>,
    maxDepth: 0,
    complexity: 0,
  };

  // Count nodes by type
  nodes.forEach((node) => {
    const type = node.type || 'UNKNOWN';
    stats.nodesByType[type] = (stats.nodesByType[type] || 0) + 1;
  });

  // Calculate max depth (longest path from trigger)
  const triggerNodes = nodes.filter((n) => n.type === 'TRIGGER');
  if (triggerNodes.length > 0) {
    stats.maxDepth = calculateMaxDepth(triggerNodes[0].id, edges);
  }

  // Calculate complexity (simple metric: nodes + edges + conditions * 2)
  stats.complexity =
    nodes.length + edges.length + (stats.nodesByType['CONDITION'] || 0) * 2;

  return stats;
};

/**
 * Calculate maximum depth from a starting node
 */
function calculateMaxDepth(startNodeId: string, edges: Edge[]): number {
  const visited = new Set<string>();

  const dfs = (nodeId: string, depth: number): number => {
    if (visited.has(nodeId)) {
      return depth;
    }

    visited.add(nodeId);
    let maxChildDepth = depth;

    const outgoingEdges = edges.filter((e) => e.source === nodeId);
    outgoingEdges.forEach((edge) => {
      const childDepth = dfs(edge.target, depth + 1);
      maxChildDepth = Math.max(maxChildDepth, childDepth);
    });

    return maxChildDepth;
  };

  return dfs(startNodeId, 0);
}

/**
 * Suggest fixes for common validation errors
 */
export const suggestFixes = (validationResult: ValidationResult): string[] => {
  const suggestions: string[] = [];

  validationResult.errors.forEach((error) => {
    if (error.includes('no trigger')) {
      suggestions.push('Add a Trigger node from the palette to start your workflow');
    } else if (error.includes('not connected')) {
      suggestions.push('Connect all nodes to the main workflow path');
    } else if (error.includes('circular')) {
      suggestions.push('Remove circular connections or add exit conditions to loops');
    } else if (error.includes('no branches')) {
      suggestions.push('Add True and False branches to all Condition nodes');
    } else if (error.includes('no action type')) {
      suggestions.push('Configure the action type in the node properties panel');
    }
  });

  return suggestions;
};
