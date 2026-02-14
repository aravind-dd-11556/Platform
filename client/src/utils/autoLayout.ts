import dagre from 'dagre';
import { Node, Edge } from 'reactflow';

/**
 * Auto-layout nodes using Dagre graph layout algorithm
 * Arranges nodes in a top-to-bottom hierarchical layout
 */
export const getLayoutedElements = (
  nodes: Node[],
  edges: Edge[],
  direction: 'TB' | 'LR' = 'TB'
): { nodes: Node[]; edges: Edge[] } => {
  const dagreGraph = new dagre.graphlib.Graph();
  dagreGraph.setDefaultEdgeLabel(() => ({}));

  // Set graph layout direction (TB = top-to-bottom, LR = left-to-right)
  dagreGraph.setGraph({ rankdir: direction });

  // Node dimensions based on type
  const getNodeDimensions = (node: Node): { width: number; height: number } => {
    switch (node.type) {
      case 'TRIGGER':
        return { width: 220, height: 100 };
      case 'ACTION':
        return { width: 200, height: 90 };
      case 'CONDITION':
        return { width: 180, height: 180 }; // Diamond shape needs more space
      case 'WAIT':
        return { width: 180, height: 80 };
      case 'APPROVAL':
        return { width: 200, height: 90 };
      case 'LOOP':
        return { width: 200, height: 90 };
      case 'SUBFLOW':
        return { width: 200, height: 80 };
      default:
        return { width: 200, height: 80 };
    }
  };

  // Add nodes to dagre graph
  nodes.forEach((node) => {
    const dimensions = getNodeDimensions(node);
    dagreGraph.setNode(node.id, dimensions);
  });

  // Add edges to dagre graph
  edges.forEach((edge) => {
    dagreGraph.setEdge(edge.source, edge.target);
  });

  // Calculate layout
  dagre.layout(dagreGraph);

  // Apply calculated positions to nodes
  const layoutedNodes = nodes.map((node) => {
    const nodeWithPosition = dagreGraph.node(node.id);
    const dimensions = getNodeDimensions(node);

    return {
      ...node,
      position: {
        // Center the node on the calculated position
        x: nodeWithPosition.x - dimensions.width / 2,
        y: nodeWithPosition.y - dimensions.height / 2,
      },
    };
  });

  return { nodes: layoutedNodes, edges };
};

/**
 * Auto-layout with custom spacing
 */
export const getLayoutedElementsWithSpacing = (
  nodes: Node[],
  edges: Edge[],
  nodeSpacing: number = 80,
  rankSpacing: number = 120,
  direction: 'TB' | 'LR' = 'TB'
): { nodes: Node[]; edges: Edge[] } => {
  const dagreGraph = new dagre.graphlib.Graph();
  dagreGraph.setDefaultEdgeLabel(() => ({}));

  dagreGraph.setGraph({
    rankdir: direction,
    nodesep: nodeSpacing, // Horizontal spacing between nodes
    ranksep: rankSpacing, // Vertical spacing between ranks/levels
  });

  const getNodeDimensions = (node: Node): { width: number; height: number } => {
    switch (node.type) {
      case 'TRIGGER':
        return { width: 220, height: 100 };
      case 'ACTION':
        return { width: 200, height: 90 };
      case 'CONDITION':
        return { width: 180, height: 180 };
      case 'WAIT':
        return { width: 180, height: 80 };
      case 'APPROVAL':
        return { width: 200, height: 90 };
      case 'LOOP':
        return { width: 200, height: 90 };
      case 'SUBFLOW':
        return { width: 200, height: 80 };
      default:
        return { width: 200, height: 80 };
    }
  };

  nodes.forEach((node) => {
    const dimensions = getNodeDimensions(node);
    dagreGraph.setNode(node.id, dimensions);
  });

  edges.forEach((edge) => {
    dagreGraph.setEdge(edge.source, edge.target);
  });

  dagre.layout(dagreGraph);

  const layoutedNodes = nodes.map((node) => {
    const nodeWithPosition = dagreGraph.node(node.id);
    const dimensions = getNodeDimensions(node);

    return {
      ...node,
      position: {
        x: nodeWithPosition.x - dimensions.width / 2,
        y: nodeWithPosition.y - dimensions.height / 2,
      },
    };
  });

  return { nodes: layoutedNodes, edges };
};

/**
 * Simple grid layout for nodes without connections
 */
export const getGridLayout = (nodes: Node[], columns: number = 3): Node[] => {
  const COLUMN_WIDTH = 250;
  const ROW_HEIGHT = 150;
  const START_X = 50;
  const START_Y = 50;

  return nodes.map((node, index) => {
    const column = index % columns;
    const row = Math.floor(index / columns);

    return {
      ...node,
      position: {
        x: START_X + column * COLUMN_WIDTH,
        y: START_Y + row * ROW_HEIGHT,
      },
    };
  });
};
