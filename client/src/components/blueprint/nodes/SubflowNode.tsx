import React from 'react';
import { Box, Typography } from '@mui/material';
import { Handle, Position, NodeProps } from 'reactflow';
import AccountTreeIcon from '@mui/icons-material/AccountTree';

export const SubflowNode: React.FC<NodeProps> = ({ data }) => {
  return (
    <>
      <Handle type="target" position={Position.Top} id="subflow-in" />

      <Box
        sx={{
          padding: 2,
          borderRadius: 2,
          border: 2,
          borderColor: 'teal',
          bgcolor: '#e0f2f1',
          minWidth: 180,
          maxWidth: 250,
          boxShadow: 2,
        }}
      >
        <Box display="flex" alignItems="center" gap={1} mb={0.5}>
          <AccountTreeIcon fontSize="small" sx={{ color: 'teal' }} />
          <Typography variant="body2" fontWeight="bold" sx={{ color: 'teal' }}>
            {data.label || 'Subflow'}
          </Typography>
        </Box>
        <Typography variant="caption" color="text.secondary">
          {data.config?.workflowName || data.config?.workflowId || 'Not configured'}
        </Typography>
      </Box>

      <Handle type="source" position={Position.Bottom} id="subflow-out" />
    </>
  );
};
