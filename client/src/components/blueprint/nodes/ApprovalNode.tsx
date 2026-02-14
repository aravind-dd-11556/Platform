import React from 'react';
import { Box, Typography } from '@mui/material';
import { Handle, Position, NodeProps } from 'reactflow';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';

export const ApprovalNode: React.FC<NodeProps> = ({ data }) => {
  return (
    <>
      <Handle type="target" position={Position.Top} id="approval-in" />

      <Box
        sx={{
          padding: 2,
          borderRadius: 2,
          border: 2,
          borderColor: 'secondary.main',
          bgcolor: 'secondary.light',
          minWidth: 180,
          maxWidth: 250,
          boxShadow: 2,
        }}
      >
        <Box display="flex" alignItems="center" gap={1} mb={0.5}>
          <CheckCircleIcon fontSize="small" color="secondary" />
          <Typography variant="body2" fontWeight="bold" color="secondary.dark">
            {data.label || 'Approval'}
          </Typography>
        </Box>
        <Typography variant="caption" color="text.secondary">
          {data.config?.approverType || 'Not configured'}
        </Typography>
      </Box>

      <Handle type="source" position={Position.Bottom} id="approval-out" />
    </>
  );
};
