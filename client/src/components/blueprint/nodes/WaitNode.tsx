import React from 'react';
import { Box, Typography } from '@mui/material';
import { Handle, Position, NodeProps } from 'reactflow';
import ScheduleIcon from '@mui/icons-material/Schedule';

export const WaitNode: React.FC<NodeProps> = ({ data }) => {
  return (
    <>
      <Handle type="target" position={Position.Top} id="wait-in" />

      <Box
        sx={{
          padding: 2,
          borderRadius: 2,
          border: 2,
          borderColor: 'info.main',
          bgcolor: 'info.light',
          minWidth: 180,
          maxWidth: 250,
          boxShadow: 2,
        }}
      >
        <Box display="flex" alignItems="center" gap={1} mb={0.5}>
          <ScheduleIcon fontSize="small" color="info" />
          <Typography variant="body2" fontWeight="bold" color="info.dark">
            {data.label || 'Wait'}
          </Typography>
        </Box>
        <Typography variant="caption" color="text.secondary">
          {data.config?.duration
            ? `${data.config.duration} ${data.config.durationUnit || 'SECONDS'}`
            : 'Not configured'}
        </Typography>
      </Box>

      <Handle type="source" position={Position.Bottom} id="wait-out" />
    </>
  );
};
