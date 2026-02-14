import { Box, Typography } from '@mui/material';
import {
  BarChart, Bar, LineChart, Line, PieChart, Pie, Cell,
  XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
} from 'recharts';
import type { FieldDefinition } from '@/types';

interface ChartViewProps {
  records: Record<string, unknown>[];
  fields: FieldDefinition[];
  config: Record<string, any>;
}

const COLORS = ['#8884d8', '#82ca9d', '#ffc658', '#ff7300', '#0088FE', '#00C49F', '#FFBB28', '#FF8042'];

export default function ChartView({ records, config }: ChartViewProps) {
  const chartType = (config?.chartType as string) || 'bar';
  const xAxisField = (config?.xAxisField as string) || (config?.groupByField as string);
  const yAxisField = (config?.yAxisField as string) || (config?.metricField as string);
  const aggregation = (config?.aggregation as string) || 'COUNT';

  if (!xAxisField) {
    return <Typography color="text.secondary">Chart view requires an xAxisField in config.</Typography>;
  }

  // Client-side aggregation
  const groups: Record<string, number[]> = {};
  for (const record of records) {
    const groupVal = record[xAxisField] != null ? String(record[xAxisField]) : 'Unknown';
    if (!groups[groupVal]) groups[groupVal] = [];
    if (yAxisField && record[yAxisField] != null) {
      const num = Number(record[yAxisField]);
      if (!isNaN(num)) groups[groupVal].push(num);
    } else {
      groups[groupVal].push(1);
    }
  }

  const data = Object.entries(groups).map(([name, values]) => {
    let value: number;
    switch (aggregation.toUpperCase()) {
      case 'SUM': value = values.reduce((a, b) => a + b, 0); break;
      case 'AVG': value = values.length > 0 ? values.reduce((a, b) => a + b, 0) / values.length : 0; break;
      case 'MAX': value = values.length > 0 ? Math.max(...values) : 0; break;
      case 'MIN': value = values.length > 0 ? Math.min(...values) : 0; break;
      default: value = values.length;
    }
    return { name, value: Math.round(value * 100) / 100 };
  });

  if (data.length === 0) {
    return <Typography color="text.secondary" sx={{ py: 4, textAlign: 'center' }}>No data to chart</Typography>;
  }

  return (
    <Box sx={{ width: '100%', height: 400 }}>
      <ResponsiveContainer>
        {chartType === 'pie' ? (
          <PieChart>
            <Pie data={data} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={140} label>
              {data.map((_, index) => (
                <Cell key={index} fill={COLORS[index % COLORS.length]} />
              ))}
            </Pie>
            <Tooltip />
            <Legend />
          </PieChart>
        ) : chartType === 'line' ? (
          <LineChart data={data}>
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis dataKey="name" />
            <YAxis />
            <Tooltip />
            <Legend />
            <Line type="monotone" dataKey="value" stroke="#8884d8" strokeWidth={2} />
          </LineChart>
        ) : (
          <BarChart data={data}>
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis dataKey="name" />
            <YAxis />
            <Tooltip />
            <Legend />
            <Bar dataKey="value" fill="#8884d8" />
          </BarChart>
        )}
      </ResponsiveContainer>
    </Box>
  );
}
