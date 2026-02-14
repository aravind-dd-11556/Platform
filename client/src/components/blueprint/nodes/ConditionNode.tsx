import React from 'react';
import { Box, Typography } from '@mui/material';
import { Handle, Position, NodeProps } from 'reactflow';
import CallSplitIcon from '@mui/icons-material/CallSplit';

export const ConditionNode: React.FC<NodeProps> = ({ data }) => {
  return (
    <>
      {/* Input handle */}
      <Handle type="target" position={Position.Top} id="condition-in" />

      <Box
        sx={{
          padding: 2,
          borderRadius: 1,
          border: 2,
          borderColor: 'warning.main',
          bgcolor: 'warning.light',
          minWidth: 140,
          minHeight: 80,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          flexDirection: 'column',
          boxShadow: 2,
        }}
      >
        <CallSplitIcon fontSize="small" color="warning" />
        <Typography variant="body2" fontWeight="bold" color="warning.dark" textAlign="center">
          {data.label || 'Condition'}
        </Typography>
        {data.config?.operator && (
          <Typography variant="caption" color="text.secondary">
            {data.config.operator}
          </Typography>
        )}
      </Box>

      {/* Two output handles for true/false branches */}
      <Handle type="source" position={Position.Right} id="condition-true" style={{ top: '30%' }} />
      <Handle type="source" position={Position.Left} id="condition-false" style={{ top: '30%' }} />
    </>
  );
};
