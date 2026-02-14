import { Box, Paper, Typography, Card, CardContent, Chip } from '@mui/material';
import type { FieldDefinition } from '@/types';

interface KanbanViewProps {
  records: Record<string, unknown>[];
  fields: FieldDefinition[];
  config: Record<string, any>;
  onRecordClick?: (record: Record<string, unknown>) => void;
}

export default function KanbanView({ records, fields, config, onRecordClick }: KanbanViewProps) {
  const groupByField = config?.groupByField as string;
  if (!groupByField) {
    return <Typography color="text.secondary">Kanban view requires a groupByField in config.</Typography>;
  }

  const fieldDef = fields.find((f) => f.name === groupByField);
  const options = fieldDef?.picklistValues?.split(',').map((v) => v.trim()) || [];

  // Derive columns from picklist values or actual record values
  const columnValues = options.length > 0
    ? options
    : [...new Set(records.map((r) => String(r[groupByField] || 'Unset')))];

  // Group records
  const groups: Record<string, Record<string, unknown>[]> = {};
  for (const val of columnValues) groups[val] = [];
  for (const record of records) {
    const val = record[groupByField] ? String(record[groupByField]) : 'Unset';
    if (!groups[val]) groups[val] = [];
    groups[val].push(record);
  }

  const displayFields = fields.filter((f) => f.name !== groupByField).slice(0, 3);

  return (
    <Box sx={{ display: 'flex', gap: 2, overflowX: 'auto', pb: 2, minHeight: 400 }}>
      {Object.entries(groups).map(([groupValue, groupRecords]) => (
        <Paper
          key={groupValue}
          sx={{ minWidth: 280, maxWidth: 320, bgcolor: 'grey.50', p: 1.5, flexShrink: 0 }}
          variant="outlined"
        >
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 1.5 }}>
            <Typography variant="subtitle2" sx={{ fontWeight: 600 }}>{groupValue}</Typography>
            <Chip label={groupRecords.length} size="small" />
          </Box>
          <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1 }}>
            {groupRecords.map((record) => (
              <Card
                key={record.id as number}
                sx={{ cursor: onRecordClick ? 'pointer' : 'default', '&:hover': { boxShadow: 3 } }}
                onClick={() => onRecordClick?.(record)}
              >
                <CardContent sx={{ p: 1.5, '&:last-child': { pb: 1.5 } }}>
                  {displayFields.map((f) => (
                    <Typography key={f.name} variant="body2" noWrap>
                      <strong>{f.label}:</strong> {record[f.name] != null ? String(record[f.name]) : '—'}
                    </Typography>
                  ))}
                </CardContent>
              </Card>
            ))}
            {groupRecords.length === 0 && (
              <Typography variant="body2" color="text.secondary" sx={{ textAlign: 'center', py: 2 }}>
                No records
              </Typography>
            )}
          </Box>
        </Paper>
      ))}
    </Box>
  );
}
