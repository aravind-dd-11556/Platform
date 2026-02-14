import { useState } from 'react';
import { Box, Typography, IconButton, Paper, Chip } from '@mui/material';
import { ChevronLeft, ChevronRight } from '@mui/icons-material';
import type { FieldDefinition } from '@/types';

interface CalendarViewProps {
  records: Record<string, unknown>[];
  fields: FieldDefinition[];
  config: Record<string, any>;
  onRecordClick?: (record: Record<string, unknown>) => void;
}

const DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

export default function CalendarView({ records, config, fields, onRecordClick }: CalendarViewProps) {
  const [currentDate, setCurrentDate] = useState(new Date());
  const dateField = (config?.startDateField as string) || (config?.dateField as string);
  const titleField = config?.titleField as string;

  if (!dateField) {
    return <Typography color="text.secondary">Calendar view requires a dateField in config.</Typography>;
  }

  const year = currentDate.getFullYear();
  const month = currentDate.getMonth();
  const firstDay = new Date(year, month, 1).getDay();
  const daysInMonth = new Date(year, month + 1, 0).getDate();

  const cells: (number | null)[] = [];
  for (let i = 0; i < firstDay; i++) cells.push(null);
  for (let d = 1; d <= daysInMonth; d++) cells.push(d);
  while (cells.length % 7 !== 0) cells.push(null);

  // Group records by day
  const recordsByDate: Record<number, Record<string, unknown>[]> = {};
  for (const record of records) {
    const dateVal = record[dateField];
    if (!dateVal) continue;
    const d = new Date(String(dateVal));
    if (d.getFullYear() === year && d.getMonth() === month) {
      const day = d.getDate();
      if (!recordsByDate[day]) recordsByDate[day] = [];
      recordsByDate[day].push(record);
    }
  }

  const getTitle = (record: Record<string, unknown>) => {
    if (titleField && record[titleField]) return String(record[titleField]);
    const firstField = fields.find((f) => f.fieldType === 'TEXT');
    if (firstField && record[firstField.name]) return String(record[firstField.name]);
    return `#${record.id}`;
  };

  const today = new Date();
  const isToday = (day: number) =>
    day === today.getDate() && month === today.getMonth() && year === today.getFullYear();

  return (
    <Box>
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 2, mb: 2 }}>
        <IconButton onClick={() => setCurrentDate(new Date(year, month - 1, 1))}>
          <ChevronLeft />
        </IconButton>
        <Typography variant="h6">
          {currentDate.toLocaleString('default', { month: 'long', year: 'numeric' })}
        </Typography>
        <IconButton onClick={() => setCurrentDate(new Date(year, month + 1, 1))}>
          <ChevronRight />
        </IconButton>
      </Box>
      <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', gap: 0.5 }}>
        {DAYS.map((day) => (
          <Box key={day} sx={{ textAlign: 'center', py: 0.5 }}>
            <Typography variant="caption" fontWeight={600}>{day}</Typography>
          </Box>
        ))}
        {cells.map((day, idx) => (
          <Paper
            key={idx}
            variant="outlined"
            sx={{ minHeight: 80, p: 0.5, bgcolor: day ? 'background.paper' : 'grey.50' }}
          >
            {day && (
              <>
                <Typography
                  variant="caption"
                  sx={{ fontWeight: isToday(day) ? 700 : 400, color: isToday(day) ? 'primary.main' : 'text.primary' }}
                >
                  {day}
                </Typography>
                <Box sx={{ mt: 0.25 }}>
                  {(recordsByDate[day] || []).slice(0, 3).map((record) => (
                    <Chip
                      key={record.id as number}
                      label={getTitle(record)}
                      size="small"
                      sx={{ mb: 0.25, maxWidth: '100%', cursor: 'pointer' }}
                      onClick={() => onRecordClick?.(record)}
                    />
                  ))}
                  {(recordsByDate[day] || []).length > 3 && (
                    <Typography variant="caption" color="text.secondary">
                      +{(recordsByDate[day] || []).length - 3} more
                    </Typography>
                  )}
                </Box>
              </>
            )}
          </Paper>
        ))}
      </Box>
    </Box>
  );
}
