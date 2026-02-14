import React from 'react';
import { Box, Typography } from '@mui/material';
import { Handle, Position, NodeProps } from 'reactflow';
import LoopIcon from '@mui/icons-material/Loop';

export const LoopNode: React.FC<NodeProps> = ({ data }) => {
  return (
    <>
      <Handle type="target" position={Position.Top} id="loop-in" />

      <Box
        sx={{
          padding: 2,
          borderRadius: 2,
          border: 2,
          borderColor: 'purple',
          bgcolor: '#f3e5f5',
          minWidth: 180,
          maxWidth: 250,
          boxShadow: 2,
        }}
      >
        <Box display="flex" alignItems="center" gap={1} mb={0.5}>
          <LoopIcon fontSize="small" sx={{ color: 'purple' }} />
          <Typography variant="body2" fontWeight="bold" sx={{ color: 'purple' }}>
            {data.label || 'Loop'}
          </Typography>
        </Box>
        <Typography variant="caption" color="text.secondary">
          {data.config?.loopType || 'Not configured'}
        </Typography>
      </Box>

      {/* Loop body output */}
      <Handle type="source" position={Position.Bottom} id="loop-body" />
      {/* Exit loop output */}
      <Handle type="source" position={Position.Right} id="loop-exit" style={{ top: '50%' }} />
    </>
  );
};
