import React from 'react';
import { Box, Typography } from '@mui/material';
import { Handle, Position, NodeProps } from 'reactflow';
import PlayArrowIcon from '@mui/icons-material/PlayArrow';

export const TriggerNode: React.FC<NodeProps> = ({ data }) => {
  return (
    <>
      <Box
        sx={{
          padding: 2,
          borderRadius: 2,
          border: 2,
          borderColor: 'success.main',
          bgcolor: 'success.light',
          minWidth: 180,
          maxWidth: 250,
          boxShadow: 2,
        }}
      >
        <Box display="flex" alignItems="center" gap={1} mb={0.5}>
          <PlayArrowIcon fontSize="small" color="success" />
          <Typography variant="body2" fontWeight="bold" color="success.dark">
            {data.label || 'Trigger'}
          </Typography>
        </Box>
        <Typography variant="caption" color="text.secondary">
          {data.config?.entityName || data.config?.triggerType || 'Not configured'}
        </Typography>
      </Box>
      {/* Output handle only (triggers don't have inputs) */}
      <Handle type="source" position={Position.Bottom} id="trigger-out" />
    </>
  );
};
