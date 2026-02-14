import React from 'react';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';
import { Box, Typography } from '@mui/material';

interface Props {
  title: string;
  labels: string[];
  values: number[];
  color?: string;
}

const BarChartWidget: React.FC<Props> = ({ title, labels, values, color = '#1976d2' }) => {
  const data = labels.map((label, i) => ({ name: label, value: values[i] || 0 }));

  return (
    <Box>
      <Typography variant="subtitle2" gutterBottom>{title}</Typography>
      <ResponsiveContainer width="100%" height={280}>
        <BarChart data={data} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
          <CartesianGrid strokeDasharray="3 3" />
          <XAxis dataKey="name" tick={{ fontSize: 12 }} />
          <YAxis tick={{ fontSize: 12 }} />
          <Tooltip />
          <Bar dataKey="value" fill={color} radius={[4, 4, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </Box>
  );
};

export default BarChartWidget;
