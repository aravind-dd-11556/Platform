import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Box, Button, Typography } from '@mui/material';
import { Add as AddIcon } from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { deleteEntity } from '@/store/entitySlice';
import DataTable, { type Column } from '@/components/common/DataTable';
import EntityFormDialog from './EntityFormDialog';

const columns: Column[] = [
  { id: 'name', label: 'Name' },
  { id: 'label', label: 'Label' },
  { id: 'module', label: 'Module' },
  { id: 'status', label: 'Status', width: 100 },
  { id: 'createdAt', label: 'Created', sortable: false, width: 180 },
];

export default function EntityList() {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { entities, loading } = useAppSelector((state) => state.entities);
  const [showDialog, setShowDialog] = useState(false);

  const handleDelete = async (row: Record<string, unknown>) => {
    if (window.confirm(`Delete entity "${row.label}"?`)) {
      await dispatch(deleteEntity(row.id as number));
    }
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5" sx={{ flexGrow: 1 }}>
          Entity Definitions
        </Typography>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setShowDialog(true)}>
          Create Entity
        </Button>
      </Box>

      <DataTable
        columns={columns}
        rows={entities as unknown as Record<string, unknown>[]}
        loading={loading}
        onRowClick={(row) => navigate(`/entities/${row.id}`)}
        onDelete={handleDelete}
      />

      <EntityFormDialog open={showDialog} onClose={() => setShowDialog(false)} />
    </Box>
  );
}
