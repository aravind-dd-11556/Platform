import { useState, useEffect } from 'react';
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
  FormControl,
  InputLabel,
  Select,
  MenuItem,
  FormControlLabel,
  Checkbox,
} from '@mui/material';
import { useAppDispatch } from '@/store/hooks';
import { createField, updateField } from '@/store/fieldSlice';
import type { FieldDefinition, FieldCreateRequest, FieldUpdateRequest } from '@/types';
import { FIELD_TYPES } from '@/types';

interface Props {
  open: boolean;
  entityId: number;
  field: FieldDefinition | null; // null = create mode
  onClose: () => void;
}

const PICKLIST_TYPES = ['PICKLIST', 'MULTI_SELECT_PICKLIST', 'STATUS'];

export default function FieldFormDialog({ open, entityId, field, onClose }: Props) {
  const dispatch = useAppDispatch();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const isEdit = !!field;

  const [form, setForm] = useState({
    name: '',
    label: '',
    fieldType: 'TEXT',
    description: '',
    defaultValue: '',
    picklistValues: '',
    maxLength: '',
    required: false,
    unique: false,
    validationRegex: '',
    minValue: '',
    maxValue: '',
    autoNumberPrefix: '',
    autoNumberFormat: '',
    autoNumberStartValue: '',
  });

  useEffect(() => {
    if (field) {
      setForm({
        name: field.name,
        label: field.label,
        fieldType: field.fieldType,
        description: field.description || '',
        defaultValue: field.defaultValue || '',
        picklistValues: field.picklistValues || '',
        maxLength: field.maxLength != null ? String(field.maxLength) : '',
        required: field.required,
        unique: field.unique,
        validationRegex: field.validationRegex || '',
        minValue: field.minValue != null ? String(field.minValue) : '',
        maxValue: field.maxValue != null ? String(field.maxValue) : '',
        autoNumberPrefix: field.autoNumberPrefix || '',
        autoNumberFormat: field.autoNumberFormat || '',
        autoNumberStartValue: field.autoNumberStartValue != null ? String(field.autoNumberStartValue) : '',
      });
    } else {
      setForm({
        name: '',
        label: '',
        fieldType: 'TEXT',
        description: '',
        defaultValue: '',
        picklistValues: '',
        maxLength: '',
        required: false,
        unique: false,
        validationRegex: '',
        minValue: '',
        maxValue: '',
        autoNumberPrefix: '',
        autoNumberFormat: '',
        autoNumberStartValue: '',
      });
    }
    setError('');
  }, [field, open]);

  const handleChange = (name: string, value: unknown) => {
    setForm((prev) => ({ ...prev, [name]: value }));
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
      if (isEdit) {
        const request: FieldUpdateRequest = {
          name: form.name,
          label: form.label,
          description: form.description || undefined,
          defaultValue: form.defaultValue || undefined,
          picklistValues: form.picklistValues || undefined,
          maxLength: form.maxLength ? Number(form.maxLength) : undefined,
          required: form.required,
          unique: form.unique,
          validationRegex: form.validationRegex || undefined,
          minValue: form.minValue ? Number(form.minValue) : undefined,
          maxValue: form.maxValue ? Number(form.maxValue) : undefined,
        };
        await dispatch(updateField({ entityId, fieldId: field!.id, request })).unwrap();
      } else {
        const request: FieldCreateRequest = {
          name: form.name,
          label: form.label,
          fieldType: form.fieldType,
          description: form.description || undefined,
          defaultValue: form.defaultValue || undefined,
          picklistValues: form.picklistValues || undefined,
          maxLength: form.maxLength ? Number(form.maxLength) : undefined,
          required: form.required,
          unique: form.unique,
          validationRegex: form.validationRegex || undefined,
          minValue: form.minValue ? Number(form.minValue) : undefined,
          maxValue: form.maxValue ? Number(form.maxValue) : undefined,
          autoNumberPrefix: form.autoNumberPrefix || undefined,
          autoNumberFormat: form.autoNumberFormat || undefined,
          autoNumberStartValue: form.autoNumberStartValue ? Number(form.autoNumberStartValue) : undefined,
        };
        await dispatch(createField({ entityId, request })).unwrap();
      }
      onClose();
    } catch (err: unknown) {
      const msg =
        (err as { message?: string })?.message || 'Failed to save field';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  const showPicklist = PICKLIST_TYPES.includes(form.fieldType);
  const showMaxLength = ['TEXT', 'MULTI_LINE_TEXT', 'RICH_TEXT', 'AUTO_NUMBER', 'EXTERNAL_ID'].includes(form.fieldType);
  const showMinMax = ['NUMBER', 'DECIMAL', 'PERCENT', 'CURRENCY', 'RATING', 'PROGRESS'].includes(form.fieldType);

  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle>{isEdit ? 'Edit Field' : 'Create Field'}</DialogTitle>
      <DialogContent>
        <Grid container spacing={2} sx={{ mt: 0.5 }}>
          <Grid item xs={12} sm={6}>
            <TextField
              fullWidth
              required
              label="Name"
              value={form.name}
              onChange={(e) => handleChange('name', e.target.value)}
              placeholder="e.g. firstName"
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
              placeholder="e.g. First Name"
            />
          </Grid>
          <Grid item xs={12} sm={6}>
            <FormControl fullWidth required disabled={isEdit}>
              <InputLabel>Field Type</InputLabel>
              <Select
                value={form.fieldType}
                label="Field Type"
                onChange={(e) => handleChange('fieldType', e.target.value)}
              >
                {FIELD_TYPES.map((type) => (
                  <MenuItem key={type} value={type}>
                    {type.replace(/_/g, ' ')}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Grid>
          <Grid item xs={12} sm={6}>
            <TextField
              fullWidth
              label="Default Value"
              value={form.defaultValue}
              onChange={(e) => handleChange('defaultValue', e.target.value)}
            />
          </Grid>

          {showPicklist && (
            <Grid item xs={12}>
              <TextField
                fullWidth
                label="Picklist Values"
                value={form.picklistValues}
                onChange={(e) => handleChange('picklistValues', e.target.value)}
                placeholder="Option1, Option2, Option3"
                helperText="Comma-separated list of values"
              />
            </Grid>
          )}

          {showMaxLength && (
            <Grid item xs={12} sm={6}>
              <TextField
                fullWidth
                type="number"
                label="Max Length"
                value={form.maxLength}
                onChange={(e) => handleChange('maxLength', e.target.value)}
              />
            </Grid>
          )}

          {showMinMax && (
            <>
              <Grid item xs={6} sm={3}>
                <TextField
                  fullWidth
                  type="number"
                  label="Min Value"
                  value={form.minValue}
                  onChange={(e) => handleChange('minValue', e.target.value)}
                />
              </Grid>
              <Grid item xs={6} sm={3}>
                <TextField
                  fullWidth
                  type="number"
                  label="Max Value"
                  value={form.maxValue}
                  onChange={(e) => handleChange('maxValue', e.target.value)}
                />
              </Grid>
            </>
          )}

          {form.fieldType === 'AUTO_NUMBER' && (
            <>
              <Grid item xs={12} sm={4}>
                <TextField
                  fullWidth
                  label="Prefix"
                  value={form.autoNumberPrefix}
                  onChange={(e) => handleChange('autoNumberPrefix', e.target.value)}
                  placeholder="e.g. INV-"
                  helperText="Prefix before number"
                />
              </Grid>
              <Grid item xs={12} sm={4}>
                <TextField
                  fullWidth
                  label="Format"
                  value={form.autoNumberFormat}
                  onChange={(e) => handleChange('autoNumberFormat', e.target.value)}
                  placeholder="e.g. {00000}"
                  helperText="Number format (0s = padding)"
                />
              </Grid>
              <Grid item xs={12} sm={4}>
                <TextField
                  fullWidth
                  type="number"
                  label="Start Value"
                  value={form.autoNumberStartValue}
                  onChange={(e) => handleChange('autoNumberStartValue', e.target.value)}
                  placeholder="1"
                  helperText="First number"
                />
              </Grid>
            </>
          )}

          <Grid item xs={12}>
            <TextField
              fullWidth
              label="Validation Regex"
              value={form.validationRegex}
              onChange={(e) => handleChange('validationRegex', e.target.value)}
              placeholder="e.g. ^[A-Z].*"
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

          <Grid item xs={6}>
            <FormControlLabel
              control={
                <Checkbox
                  checked={form.required}
                  onChange={(e) => handleChange('required', e.target.checked)}
                />
              }
              label="Required"
            />
          </Grid>
          <Grid item xs={6}>
            <FormControlLabel
              control={
                <Checkbox
                  checked={form.unique}
                  onChange={(e) => handleChange('unique', e.target.checked)}
                />
              }
              label="Unique"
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
        <Button onClick={onClose}>Cancel</Button>
        <Button variant="contained" onClick={handleSubmit} disabled={loading}>
          {loading ? <CircularProgress size={20} /> : isEdit ? 'Update' : 'Create'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
