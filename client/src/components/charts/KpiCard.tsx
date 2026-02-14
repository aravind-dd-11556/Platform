import React from 'react';
import { Typography, Paper } from '@mui/material';

interface Props {
  title: string;
  value: number | null;
  color?: string;
}

const KpiCard: React.FC<Props> = ({ title, value, color = '#1976d2' }) => {
  const formattedValue = value != null
    ? value >= 1000000
      ? `${(value / 1000000).toFixed(1)}M`
      : value >= 1000
        ? `${(value / 1000).toFixed(1)}K`
        : value % 1 === 0
          ? value.toFixed(0)
          : value.toFixed(2)
    : '—';

  return (
    <Paper
      elevation={0}
      sx={{
        p: 3,
        textAlign: 'center',
        border: '1px solid',
        borderColor: 'divider',
        borderRadius: 2,
        height: '100%',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'center',
      }}
    >
      <Typography variant="body2" color="text.secondary" gutterBottom>
        {title}
      </Typography>
      <Typography variant="h3" sx={{ color, fontWeight: 600 }}>
        {formattedValue}
      </Typography>
    </Paper>
  );
};

export default KpiCard;
