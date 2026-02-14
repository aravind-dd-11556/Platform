import { Box, Typography, Paper } from '@mui/material';
import type { FieldDefinition } from '@/types';

interface TimelineViewProps {
  records: Record<string, unknown>[];
  fields: FieldDefinition[];
  config: Record<string, any>;
  onRecordClick?: (record: Record<string, unknown>) => void;
}

export default function TimelineView({ records, fields, config, onRecordClick }: TimelineViewProps) {
  const dateField = (config?.startDateField as string) || (config?.dateField as string);
  const titleField = config?.titleField as string;

  if (!dateField) {
    return <Typography color="text.secondary">Timeline view requires a dateField in config.</Typography>;
  }

  const sorted = [...records]
    .filter((r) => r[dateField])
    .sort((a, b) => new Date(String(a[dateField])).getTime() - new Date(String(b[dateField])).getTime());

  const displayFields = fields.filter((f) => f.name !== dateField && f.name !== titleField).slice(0, 2);

  const getTitle = (record: Record<string, unknown>) => {
    if (titleField && record[titleField]) return String(record[titleField]);
    const firstField = fields.find((f) => f.fieldType === 'TEXT');
    if (firstField && record[firstField.name]) return String(record[firstField.name]);
    return `#${record.id}`;
  };

  return (
    <Box sx={{ position: 'relative', pl: 4 }}>
      <Box
        sx={{
          position: 'absolute',
          left: 12,
          top: 0,
          bottom: 0,
          width: 2,
          bgcolor: 'primary.main',
          opacity: 0.3,
        }}
      />
      {sorted.map((record) => (
        <Box
          key={record.id as number}
          sx={{ position: 'relative', mb: 2, cursor: onRecordClick ? 'pointer' : 'default' }}
          onClick={() => onRecordClick?.(record)}
        >
          <Box
            sx={{
              position: 'absolute',
              left: -28,
              top: 12,
              width: 10,
              height: 10,
              borderRadius: '50%',
              bgcolor: 'primary.main',
            }}
          />
          <Paper variant="outlined" sx={{ p: 1.5, '&:hover': { boxShadow: 2 } }}>
            <Typography variant="caption" color="text.secondary">
              {String(record[dateField])}
            </Typography>
            <Typography variant="subtitle2" sx={{ fontWeight: 600 }}>
              {getTitle(record)}
            </Typography>
            {displayFields.map((f) => (
              <Typography key={f.name} variant="body2" color="text.secondary" noWrap>
                {f.label}: {record[f.name] != null ? String(record[f.name]) : '—'}
              </Typography>
            ))}
          </Paper>
        </Box>
      ))}
      {sorted.length === 0 && (
        <Typography color="text.secondary" sx={{ py: 4, textAlign: 'center' }}>
          No records with dates to display
        </Typography>
      )}
    </Box>
  );
}
