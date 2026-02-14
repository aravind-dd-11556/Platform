import React from 'react';
import { Box, Typography } from '@mui/material';
import { Handle, Position, NodeProps } from 'reactflow';
import BoltIcon from '@mui/icons-material/Bolt';

export const ActionNode: React.FC<NodeProps> = ({ data }) => {
  return (
    <>
      {/* Input handle */}
      <Handle type="target" position={Position.Top} id="action-in" />

      <Box
        sx={{
          padding: 2,
          borderRadius: 2,
          border: 2,
          borderColor: 'primary.main',
          bgcolor: 'primary.light',
          minWidth: 180,
          maxWidth: 250,
          boxShadow: 2,
        }}
      >
        <Box display="flex" alignItems="center" gap={1} mb={0.5}>
          <BoltIcon fontSize="small" color="primary" />
          <Typography variant="body2" fontWeight="bold" color="primary.dark">
            {data.label || 'Action'}
          </Typography>
        </Box>
        <Typography variant="caption" color="text.secondary">
          {data.config?.actionType || data.config?.description || 'Not configured'}
        </Typography>
      </Box>

      {/* Output handle */}
      <Handle type="source" position={Position.Bottom} id="action-out" />
    </>
  );
};
