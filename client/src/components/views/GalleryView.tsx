import { Card, CardContent, CardMedia, Typography, Grid } from '@mui/material';
import type { FieldDefinition } from '@/types';

interface GalleryViewProps {
  records: Record<string, unknown>[];
  fields: FieldDefinition[];
  config: Record<string, any>;
  onRecordClick?: (record: Record<string, unknown>) => void;
}

export default function GalleryView({ records, fields, config, onRecordClick }: GalleryViewProps) {
  const titleField = config?.titleField as string;
  const descriptionField = config?.descriptionField as string;
  const imageField = config?.imageField as string;
  const cardsPerRow = (config?.cardsPerRow as number) || 3;

  const getTitle = (record: Record<string, unknown>) => {
    if (titleField && record[titleField]) return String(record[titleField]);
    const firstField = fields.find((f) => f.fieldType === 'TEXT');
    if (firstField && record[firstField.name]) return String(record[firstField.name]);
    return `Record #${record.id}`;
  };

  const gridSize = Math.max(1, Math.floor(12 / cardsPerRow));

  return (
    <Grid container spacing={2}>
      {records.map((record) => (
        <Grid item xs={12} sm={6} md={gridSize} key={record.id as number}>
          <Card
            sx={{ height: '100%', cursor: onRecordClick ? 'pointer' : 'default', '&:hover': { boxShadow: 3 } }}
            onClick={() => onRecordClick?.(record)}
          >
            {imageField && record[imageField] != null ? (
              <CardMedia
                component="img"
                height="160"
                image={String(record[imageField])}
                alt={getTitle(record)}
                sx={{ objectFit: 'cover' }}
              />
            ) : null}
            <CardContent>
              <Typography variant="subtitle1" sx={{ fontWeight: 600 }} gutterBottom noWrap>
                {getTitle(record)}
              </Typography>
              {descriptionField && record[descriptionField] != null ? (
                <Typography
                  variant="body2"
                  color="text.secondary"
                  sx={{ display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}
                >
                  {String(record[descriptionField])}
                </Typography>
              ) : (
                fields.slice(0, 3).filter((f) => record[f.name] != null).map((f) => (
                  <Typography key={f.name} variant="body2" color="text.secondary" noWrap>
                    {f.label}: {String(record[f.name])}
                  </Typography>
                ))
              )}
            </CardContent>
          </Card>
        </Grid>
      ))}
      {records.length === 0 && (
        <Grid item xs={12}>
          <Typography color="text.secondary" sx={{ py: 4, textAlign: 'center' }}>
            No records to display
          </Typography>
        </Grid>
      )}
    </Grid>
  );
}
