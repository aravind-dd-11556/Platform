import { useState } from 'react';
import {
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  Button,
  TextField,
  Grid,
  CircularProgress,
  Typography,
} from '@mui/material';
import { useAppDispatch } from '@/store/hooks';
import { createEntity, fetchEntities } from '@/store/entitySlice';
import type { EntityCreateRequest } from '@/types';

interface Props {
  open: boolean;
  onClose: () => void;
}

export default function EntityFormDialog({ open, onClose }: Props) {
  const dispatch = useAppDispatch();
  const [loading, setLoading] = useState(false);
  const [form, setForm] = useState<EntityCreateRequest>({
    name: '',
    label: '',
    pluralLabel: '',
    description: '',
    module: '',
  });
  const [error, setError] = useState('');

  const handleChange = (field: keyof EntityCreateRequest, value: string) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    setError('');
  };

  const handleSubmit = async () => {
    if (!form.name.trim() || !form.label.trim()) {
      setError('Name and Label are required');
      return;
    }
    if (!/^[a-zA-Z][a-zA-Z0-9_]*$/.test(form.name)) {
      setError('Name must start with a letter and contain only letters, numbers, and underscores');
      return;
    }

    setLoading(true);
    try {
      await dispatch(createEntity(form)).unwrap();
      await dispatch(fetchEntities());
      setForm({ name: '', label: '', pluralLabel: '', description: '', module: '' });
      onClose();
    } catch (err: unknown) {
      const msg =
        (err as { message?: string })?.message || 'Failed to create entity';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  const handleClose = () => {
    setForm({ name: '', label: '', pluralLabel: '', description: '', module: '' });
    setError('');
    onClose();
  };

  return (
    <Dialog open={open} onClose={handleClose} maxWidth="sm" fullWidth>
      <DialogTitle>Create Entity Definition</DialogTitle>
      <DialogContent>
        <Grid container spacing={2} sx={{ mt: 0.5 }}>
          <Grid item xs={12} sm={6}>
            <TextField
              fullWidth
              required
              label="Name"
              value={form.name}
              onChange={(e) => handleChange('name', e.target.value)}
              placeholder="e.g. Lead"
              helperText="API name (letters, numbers, underscores)"
            />
          </Grid>
          <Grid item xs={12} sm={6}>
            <TextField
              fullWidth
              required
              label="Label"
              value={form.label}
              onChange={(e) => handleChange('label', e.target.value)}
              placeholder="e.g. Lead"
            />
          </Grid>
          <Grid item xs={12} sm={6}>
            <TextField
              fullWidth
              label="Plural Label"
              value={form.pluralLabel}
              onChange={(e) => handleChange('pluralLabel', e.target.value)}
              placeholder="e.g. Leads"
            />
          </Grid>
          <Grid item xs={12} sm={6}>
            <TextField
              fullWidth
              label="Module"
              value={form.module}
              onChange={(e) => handleChange('module', e.target.value)}
              placeholder="e.g. Sales"
            />
          </Grid>
          <Grid item xs={12}>
            <TextField
              fullWidth
              multiline
              rows={2}
              label="Description"
              value={form.description}
              onChange={(e) => handleChange('description', e.target.value)}
            />
          </Grid>
        </Grid>
        {error && (
          <Typography color="error" variant="body2" sx={{ mt: 2 }}>
            {error}
          </Typography>
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={handleClose}>Cancel</Button>
        <Button variant="contained" onClick={handleSubmit} disabled={loading}>
          {loading ? <CircularProgress size={20} /> : 'Create'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
