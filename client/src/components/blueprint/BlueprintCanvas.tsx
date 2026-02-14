import React, { useState, useEffect, useCallback, useRef } from 'react';
import { Box, Button, Snackbar, Alert, Toolbar, IconButton, Tooltip } from '@mui/material';
import ReactFlow, {
  Background,
  Controls,
  MiniMap,
  Node,
  addEdge,
  useNodesState,
  useEdgesState,
  Connection,
  ReactFlowProvider,
  ReactFlowInstance,
  BackgroundVariant,
} from 'reactflow';
import 'reactflow/dist/style.css';
import SaveIcon from '@mui/icons-material/Save';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import PlayArrowIcon from '@mui/icons-material/PlayArrow';
import AutoFixHighIcon from '@mui/icons-material/AutoFixHigh';
import UndoIcon from '@mui/icons-material/Undo';
import RedoIcon from '@mui/icons-material/Redo';

import { TriggerNode, ActionNode, ConditionNode, WaitNode, ApprovalNode, LoopNode, SubflowNode } from './nodes';
import { NodePalette } from './NodePalette';
import { PropertiesPanel } from './PropertiesPanel';
import { convertToBackend, convertFromBackend, generateNodeId } from '@/utils/blueprintConverter';
import { validateWorkflowStructure, suggestFixes } from '@/utils/blueprintValidator';
import { getLayoutedElements } from '@/utils/autoLayout';
import { workflowService } from '@/services/workflowService';

const nodeTypes = {
  TRIGGER: TriggerNode,
  ACTION: ActionNode,
  CONDITION: ConditionNode,
  WAIT: WaitNode,
  APPROVAL: ApprovalNode,
  LOOP: LoopNode,
  SUBFLOW: SubflowNode,
};

interface BlueprintCanvasProps {
  workflowId?: number;
  onSave?: () => void;
}

interface HistoryState {
  nodes: Node[];
  edges: any[];
}

export const BlueprintCanvas: React.FC<BlueprintCanvasProps> = ({ workflowId, onSave }) => {
  const [nodes, setNodes, onNodesChange] = useNodesState([]);
  const [edges, setEdges, onEdgesChange] = useEdgesState([]);
  const [selectedNode, setSelectedNode] = useState<Node | null>(null);
  const [reactFlowInstance, setReactFlowInstance] = useState<ReactFlowInstance | null>(null);
  const [saving, setSaving] = useState(false);
  const [snackbar, setSnackbar] = useState<{ open: boolean; message: string; severity: 'success' | 'error' | 'warning' }>({
    open: false,
    message: '',
    severity: 'success',
  });

  // Undo/Redo state
  const [history, setHistory] = useState<HistoryState[]>([]);
  const [historyIndex, setHistoryIndex] = useState(-1);
  const isApplyingHistory = useRef(false);

  const reactFlowWrapper = useRef<HTMLDivElement>(null);

  // Load workflow from backend
  useEffect(() => {
    if (workflowId) {
      loadWorkflow(workflowId);
    }
  }, [workflowId]);

  // Save to history when nodes or edges change
  useEffect(() => {
    if (nodes.length > 0 || edges.length > 0) {
      saveToHistory();
    }
  }, [nodes, edges]);

  // Keyboard shortcuts for undo/redo
  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key === 'z') {
        event.preventDefault();
        handleUndo();
      } else if ((event.ctrlKey || event.metaKey) && event.key === 'y') {
        event.preventDefault();
        handleRedo();
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [historyIndex, history]);

  const loadWorkflow = async (id: number) => {
    try {
      const workflow = await workflowService.getById(id);
      const { nodes: loadedNodes, edges: loadedEdges } = convertFromBackend(workflow.stepsJson);
      setNodes(loadedNodes);
      setEdges(loadedEdges);
      showSnackbar('Workflow loaded successfully', 'success');
    } catch (error) {
      console.error('Failed to load workflow:', error);
      showSnackbar('Failed to load workflow', 'error');
    }
  };

  const onConnect = useCallback(
    (connection: Connection) => {
      setEdges((eds) => addEdge({ ...connection, type: 'smoothstep' }, eds));
    },
    [setEdges]
  );

  const onDragOver = useCallback((event: React.DragEvent) => {
    event.preventDefault();
    event.dataTransfer.dropEffect = 'move';
  }, []);

  const onDrop = useCallback(
    (event: React.DragEvent) => {
      event.preventDefault();

      if (!reactFlowInstance) return;

      const data = event.dataTransfer.getData('application/reactflow');
      if (!data) return;

      const { type, label } = JSON.parse(data);
      const position = reactFlowInstance.screenToFlowPosition({
        x: event.clientX,
        y: event.clientY,
      });

      const newNode: Node = {
        id: generateNodeId(type),
        type,
        position,
        data: {
          type,
          label,
          config: {},
        },
      };

      setNodes((nds) => nds.concat(newNode));
    },
    [reactFlowInstance, setNodes]
  );

  const onNodeClick = useCallback(
    (_event: React.MouseEvent, node: Node) => {
      setSelectedNode(node);
    },
    []
  );

  const onPaneClick = useCallback(() => {
    setSelectedNode(null);
  }, []);

  const handleNodeUpdate = useCallback(
    (nodeId: string, updates: Partial<Node['data']>) => {
      setNodes((nds) =>
        nds.map((node) => {
          if (node.id === nodeId) {
            return {
              ...node,
              data: {
                ...node.data,
                ...updates,
              },
            };
          }
          return node;
        })
      );
      // Update selected node if it's the one being edited
      if (selectedNode?.id === nodeId) {
        setSelectedNode((prev) =>
          prev
            ? {
                ...prev,
                data: {
                  ...prev.data,
                  ...updates,
                },
              }
            : null
        );
      }
    },
    [setNodes, selectedNode]
  );

  const handleSave = async () => {
    if (!workflowId) {
      showSnackbar('No workflow ID provided', 'error');
      return;
    }

    setSaving(true);
    try {
      const stepsJson = convertToBackend(nodes, edges);
      await workflowService.update(workflowId, { stepsJson: JSON.stringify(stepsJson) });
      showSnackbar('Workflow saved successfully', 'success');
      onSave?.();
    } catch (error) {
      console.error('Failed to save workflow:', error);
      showSnackbar('Failed to save workflow', 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleValidate = () => {
    const { valid, errors, warnings } = validateWorkflowStructure(nodes, edges);

    if (valid && warnings.length === 0) {
      showSnackbar('Workflow is valid! ✓', 'success');
    } else if (valid && warnings.length > 0) {
      showSnackbar(`Valid with warnings: ${warnings.join('; ')}`, 'warning');
    } else {
      const suggestions = suggestFixes({ valid, errors, warnings });
      const message = errors.length > 3
        ? `${errors.length} errors found. First: ${errors[0]}`
        : `Validation failed: ${errors.join('; ')}`;
      showSnackbar(message, 'error');
      console.log('Validation errors:', errors);
      console.log('Suggestions:', suggestions);
    }
  };

  const handleAutoLayout = () => {
    if (nodes.length === 0) {
      showSnackbar('No nodes to layout', 'warning');
      return;
    }

    saveToHistory();
    const { nodes: layoutedNodes, edges: layoutedEdges } = getLayoutedElements(nodes, edges);
    setNodes(layoutedNodes);
    setEdges(layoutedEdges);
    showSnackbar('Auto-layout applied', 'success');

    // Fit view after layout
    setTimeout(() => {
      reactFlowInstance?.fitView({ padding: 0.2 });
    }, 50);
  };

  const saveToHistory = () => {
    if (isApplyingHistory.current) return;

    const newHistory = history.slice(0, historyIndex + 1);
    newHistory.push({ nodes: [...nodes], edges: [...edges] });

    // Limit history to last 50 states
    if (newHistory.length > 50) {
      newHistory.shift();
    } else {
      setHistoryIndex(historyIndex + 1);
    }

    setHistory(newHistory);
  };

  const handleUndo = () => {
    if (historyIndex <= 0) {
      showSnackbar('Nothing to undo', 'warning');
      return;
    }

    isApplyingHistory.current = true;
    const prevState = history[historyIndex - 1];
    setNodes(prevState.nodes);
    setEdges(prevState.edges);
    setHistoryIndex(historyIndex - 1);
    showSnackbar('Undo applied', 'success');

    setTimeout(() => {
      isApplyingHistory.current = false;
    }, 100);
  };

  const handleRedo = () => {
    if (historyIndex >= history.length - 1) {
      showSnackbar('Nothing to redo', 'warning');
      return;
    }

    isApplyingHistory.current = true;
    const nextState = history[historyIndex + 1];
    setNodes(nextState.nodes);
    setEdges(nextState.edges);
    setHistoryIndex(historyIndex + 1);
    showSnackbar('Redo applied', 'success');

    setTimeout(() => {
      isApplyingHistory.current = false;
    }, 100);
  };

  const showSnackbar = (message: string, severity: 'success' | 'error' | 'warning') => {
    setSnackbar({ open: true, message, severity });
  };

  const handleCloseSnackbar = () => {
    setSnackbar({ ...snackbar, open: false });
  };

  return (
    <Box display="flex" height="calc(100vh - 120px)" position="relative">
      {/* Node Palette */}
      <NodePalette />

      {/* Main Canvas */}
      <Box flex={1} ref={reactFlowWrapper}>
        {/* Toolbar */}
        <Toolbar
          sx={{
            bgcolor: 'background.paper',
            borderBottom: 1,
            borderColor: 'divider',
            minHeight: '48px !important',
            px: 2,
            gap: 1,
          }}
        >
          <Tooltip title="Save workflow">
            <IconButton onClick={handleSave} disabled={saving} color="primary" size="small">
              <SaveIcon />
            </IconButton>
          </Tooltip>

          <Tooltip title="Validate workflow">
            <IconButton onClick={handleValidate} color="success" size="small">
              <CheckCircleIcon />
            </IconButton>
          </Tooltip>

          <Tooltip title="Auto layout">
            <IconButton onClick={handleAutoLayout} size="small">
              <AutoFixHighIcon />
            </IconButton>
          </Tooltip>

          <Box sx={{ borderLeft: 1, borderColor: 'divider', height: 24, mx: 1 }} />

          <Tooltip title="Undo (Ctrl+Z)">
            <span>
              <IconButton
                size="small"
                onClick={handleUndo}
                disabled={historyIndex <= 0}
              >
                <UndoIcon />
              </IconButton>
            </span>
          </Tooltip>

          <Tooltip title="Redo (Ctrl+Y)">
            <span>
              <IconButton
                size="small"
                onClick={handleRedo}
                disabled={historyIndex >= history.length - 1}
              >
                <RedoIcon />
              </IconButton>
            </span>
          </Tooltip>

          <Box flex={1} />

          <Button
            variant="outlined"
            size="small"
            startIcon={<PlayArrowIcon />}
            disabled
          >
            Test Run
          </Button>

          <Button
            variant="contained"
            size="small"
            startIcon={<SaveIcon />}
            onClick={handleSave}
            disabled={saving}
          >
            {saving ? 'Saving...' : 'Save'}
          </Button>
        </Toolbar>

        {/* React Flow Canvas */}
        <ReactFlow
          nodes={nodes}
          edges={edges}
          onNodesChange={onNodesChange}
          onEdgesChange={onEdgesChange}
          onConnect={onConnect}
          onInit={setReactFlowInstance}
          onDrop={onDrop}
          onDragOver={onDragOver}
          onNodeClick={onNodeClick}
          onPaneClick={onPaneClick}
          nodeTypes={nodeTypes}
          fitView
          attributionPosition="bottom-left"
        >
          <Background variant={BackgroundVariant.Dots} gap={16} size={1} />
          <Controls />
          <MiniMap
            nodeColor={(node) => {
              switch (node.type) {
                case 'TRIGGER':
                  return '#4caf50';
                case 'ACTION':
                  return '#2196f3';
                case 'CONDITION':
                  return '#ff9800';
                case 'WAIT':
                  return '#00bcd4';
                case 'APPROVAL':
                  return '#9c27b0';
                case 'LOOP':
                  return '#673ab7';
                case 'SUBFLOW':
                  return '#009688';
                default:
                  return '#999';
              }
            }}
            style={{ backgroundColor: '#f5f5f5' }}
          />
        </ReactFlow>
      </Box>

      {/* Properties Panel */}
      {selectedNode && (
        <PropertiesPanel
          node={selectedNode}
          onUpdate={handleNodeUpdate}
          onClose={() => setSelectedNode(null)}
        />
      )}

      {/* Snackbar for notifications */}
      <Snackbar
        open={snackbar.open}
        autoHideDuration={4000}
        onClose={handleCloseSnackbar}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
      >
        <Alert onClose={handleCloseSnackbar} severity={snackbar.severity} sx={{ width: '100%' }}>
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Box>
  );
};

// Wrapper with ReactFlowProvider
export const BlueprintCanvasWithProvider: React.FC<BlueprintCanvasProps> = (props) => (
  <ReactFlowProvider>
    <BlueprintCanvas {...props} />
  </ReactFlowProvider>
);
