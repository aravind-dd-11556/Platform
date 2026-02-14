import { useMemo } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Box, Button } from '@mui/material';
import { Add as AddIcon } from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { deleteRecord } from '@/store/recordSlice';
import DataTable, { type Column } from '@/components/common/DataTable';

const LOOKUP_TYPES = new Set(['LOOKUP']);

interface RecordListProps {
  onPageChange: (page: number) => void;
  sortBy: string;
  sortDir: 'asc' | 'desc';
  onSortChange: (field: string) => void;
}

export default function RecordList({ onPageChange, sortBy, sortDir, onSortChange }: RecordListProps) {
  const { entityId } = useParams();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { fields } = useAppSelector((state) => state.fields);
  const { records, pagination, loading } = useAppSelector((state) => state.records);

  const columns: Column[] = fields.map((f) => ({
    id: f.name,
    label: f.label,
    width: f.fieldType === 'MULTI_LINE_TEXT' ? 200 : undefined,
  }));

  // For LOOKUP fields, show the _display value instead of raw ID
  const displayRows = useMemo(() => {
    const lookupFields = fields.filter((f) => LOOKUP_TYPES.has(f.fieldType));
    if (lookupFields.length === 0) return records;
    return (records as unknown as Record<string, unknown>[]).map((row) => {
      const mapped = { ...row };
      for (const f of lookupFields) {
        const displayVal = row[f.name + '_display'];
        if (displayVal != null) {
          mapped[f.name] = displayVal;
        }
      }
      return mapped;
    });
  }, [records, fields]);

  const handleDelete = async (row: Record<string, unknown>) => {
    if (window.confirm('Delete this record?')) {
      await dispatch(deleteRecord({ entityId: Number(entityId), recordId: row.id as number }));
    }
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
        <Button
          variant="contained"
          startIcon={<AddIcon />}
          onClick={() => navigate(`/entities/${entityId}/records/new`)}
        >
          Create Record
        </Button>
      </Box>
      <DataTable
        columns={columns}
        rows={displayRows as unknown as Record<string, unknown>[]}
        pagination={pagination}
        sortBy={sortBy}
        sortDir={sortDir}
        loading={loading}
        onPageChange={onPageChange}
        onSortChange={onSortChange}
        onRowClick={(row) => navigate(`/entities/${entityId}/records/${row.id}`)}
        onDelete={handleDelete}
      />
    </Box>
  );
}
