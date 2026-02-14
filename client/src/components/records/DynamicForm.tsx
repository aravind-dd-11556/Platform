import {
  TextField,
  FormControlLabel,
  Checkbox,
  FormControl,
  InputLabel,
  Select,
  MenuItem,
  Grid,
  Autocomplete,
  Chip,
} from '@mui/material';
import type { FieldDefinition } from '@/types';
import LookupField from './LookupField';

interface DynamicFormProps {
  fields: FieldDefinition[];
  values: Record<string, unknown>;
  onChange: (name: string, value: unknown) => void;
  errors?: Record<string, string>;
}

const COMPUTED_TYPES = new Set(['FORMULA', 'ROLLUP_SUMMARY', 'MIRROR', 'AUTO_NUMBER']);

const COUNTRIES = [
  'Afghanistan', 'Albania', 'Algeria', 'Andorra', 'Angola', 'Argentina', 'Armenia', 'Australia',
  'Austria', 'Azerbaijan', 'Bahamas', 'Bahrain', 'Bangladesh', 'Barbados', 'Belarus', 'Belgium',
  'Bolivia', 'Bosnia and Herzegovina', 'Botswana', 'Brazil', 'Brunei', 'Bulgaria', 'Cambodia',
  'Cameroon', 'Canada', 'Chile', 'China', 'Colombia', 'Costa Rica', 'Croatia', 'Cuba', 'Cyprus',
  'Czech Republic', 'Denmark', 'Dominican Republic', 'Ecuador', 'Egypt', 'El Salvador', 'Estonia',
  'Ethiopia', 'Finland', 'France', 'Georgia', 'Germany', 'Ghana', 'Greece', 'Guatemala', 'Haiti',
  'Honduras', 'Hungary', 'Iceland', 'India', 'Indonesia', 'Iran', 'Iraq', 'Ireland', 'Israel',
  'Italy', 'Jamaica', 'Japan', 'Jordan', 'Kazakhstan', 'Kenya', 'Kuwait', 'Latvia', 'Lebanon',
  'Libya', 'Lithuania', 'Luxembourg', 'Malaysia', 'Maldives', 'Malta', 'Mexico', 'Moldova',
  'Monaco', 'Mongolia', 'Montenegro', 'Morocco', 'Mozambique', 'Myanmar', 'Nepal', 'Netherlands',
  'New Zealand', 'Nicaragua', 'Nigeria', 'North Macedonia', 'Norway', 'Oman', 'Pakistan', 'Panama',
  'Paraguay', 'Peru', 'Philippines', 'Poland', 'Portugal', 'Qatar', 'Romania', 'Russia', 'Rwanda',
  'Saudi Arabia', 'Senegal', 'Serbia', 'Singapore', 'Slovakia', 'Slovenia', 'South Africa',
  'South Korea', 'Spain', 'Sri Lanka', 'Sudan', 'Sweden', 'Switzerland', 'Taiwan', 'Tanzania',
  'Thailand', 'Tunisia', 'Turkey', 'Uganda', 'Ukraine', 'United Arab Emirates', 'United Kingdom',
  'United States', 'Uruguay', 'Uzbekistan', 'Venezuela', 'Vietnam', 'Yemen', 'Zambia', 'Zimbabwe',
];

export default function DynamicForm({ fields, values, onChange, errors }: DynamicFormProps) {
  return (
    <Grid container spacing={2.5}>
      {fields.map((field) => (
        <Grid item xs={12} sm={getGridSize(field.fieldType)} key={field.id}>
          {renderField(field, values, onChange, errors?.[field.name])}
        </Grid>
      ))}
    </Grid>
  );
}

function renderField(
  field: FieldDefinition,
  values: Record<string, unknown>,
  onChange: (name: string, value: unknown) => void,
  error?: string
) {
  const value = values[field.name];
  const strValue = value != null ? String(value) : '';

  // Computed fields are read-only
  if (COMPUTED_TYPES.has(field.fieldType)) {
    return (
      <TextField
        fullWidth
        label={field.label}
        value={strValue}
        disabled
        helperText={`Computed (${field.fieldType.toLowerCase().replace('_', ' ')})`}
        InputLabelProps={{ shrink: !!strValue }}
      />
    );
  }

  switch (field.fieldType) {
    case 'LOOKUP':
      return (
        <LookupField
          lookupEntityName={field.lookupEntityName || ''}
          lookupFieldName={field.lookupFieldName || 'name'}
          value={value}
          onChange={onChange}
          fieldName={field.name}
          label={field.label}
          required={field.required}
          error={error}
          displayValue={values[field.name + '_display'] as string | undefined}
        />
      );

    case 'CHECKBOX':
      return (
        <FormControlLabel
          control={
            <Checkbox
              checked={Boolean(value)}
              onChange={(e) => onChange(field.name, e.target.checked)}
            />
          }
          label={field.label}
        />
      );

    case 'PICKLIST':
    case 'STATUS': {
      const options = field.picklistValues?.split(',').map((v) => v.trim()) || [];
      return (
        <FormControl fullWidth error={!!error} required={field.required}>
          <InputLabel>{field.label}</InputLabel>
          <Select
            value={strValue}
            label={field.label}
            onChange={(e) => onChange(field.name, e.target.value)}
          >
            <MenuItem value="">
              <em>None</em>
            </MenuItem>
            {options.map((opt) => (
              <MenuItem key={opt} value={opt}>
                {opt}
              </MenuItem>
            ))}
          </Select>
        </FormControl>
      );
    }

    case 'MULTI_LINE_TEXT':
    case 'RICH_TEXT':
      return (
        <TextField
          fullWidth
          multiline
          rows={field.fieldType === 'RICH_TEXT' ? 6 : 4}
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          placeholder={field.placeholder || undefined}
        />
      );

    case 'NUMBER':
    case 'RATING':
    case 'PROGRESS':
    case 'DECIMAL':
    case 'PERCENT':
    case 'CURRENCY':
      return (
        <TextField
          fullWidth
          type="number"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value === '' ? '' : Number(e.target.value))}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          placeholder={field.placeholder || undefined}
          inputProps={{
            min: field.minValue ?? undefined,
            max: field.maxValue ?? undefined,
          }}
        />
      );

    case 'EMAIL':
      return (
        <TextField
          fullWidth
          type="email"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          placeholder={field.placeholder || undefined}
        />
      );

    case 'URL':
      return (
        <TextField
          fullWidth
          type="url"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          placeholder={field.placeholder || 'https://'}
        />
      );

    case 'PHONE':
      return (
        <TextField
          fullWidth
          type="tel"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          placeholder={field.placeholder || undefined}
        />
      );

    case 'DATE':
      return (
        <TextField
          fullWidth
          type="date"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          InputLabelProps={{ shrink: true }}
        />
      );

    case 'DATE_TIME':
      return (
        <TextField
          fullWidth
          type="datetime-local"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          InputLabelProps={{ shrink: true }}
        />
      );

    case 'MULTI_SELECT_PICKLIST': {
      const options = field.picklistValues?.split(',').map((v) => v.trim()) || [];
      const selected = strValue ? strValue.split(',').map((v) => v.trim()) : [];
      return (
        <Autocomplete
          multiple
          options={options}
          value={selected}
          onChange={(_, newValue) => onChange(field.name, newValue.join(','))}
          renderTags={(value, getTagProps) =>
            value.map((option, index) => (
              <Chip label={option} size="small" {...getTagProps({ index })} key={option} />
            ))
          }
          renderInput={(params) => (
            <TextField
              {...params}
              label={field.label}
              required={field.required}
              error={!!error}
              helperText={error || field.helpText}
            />
          )}
        />
      );
    }

    case 'TAGS': {
      const tags = strValue ? strValue.split(',').map((v) => v.trim()).filter(Boolean) : [];
      return (
        <Autocomplete
          multiple
          freeSolo
          options={[] as string[]}
          value={tags}
          onChange={(_, newValue) => onChange(field.name, (newValue as string[]).join(','))}
          renderTags={(value, getTagProps) =>
            value.map((option, index) => (
              <Chip label={String(option)} size="small" {...getTagProps({ index })} key={String(option)} />
            ))
          }
          renderInput={(params) => (
            <TextField
              {...params}
              label={field.label}
              required={field.required}
              error={!!error}
              helperText={error || field.helpText || 'Type and press Enter to add tags'}
              placeholder={field.placeholder || 'Add tag...'}
            />
          )}
        />
      );
    }

    case 'USER_FIELD':
      return (
        <LookupField
          lookupEntityName="User"
          lookupFieldName="username"
          value={value}
          onChange={onChange}
          fieldName={field.name}
          label={field.label}
          required={field.required}
          error={error}
        />
      );

    case 'PEOPLE':
      return (
        <TextField
          fullWidth
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText || 'Comma-separated user IDs'}
          placeholder={field.placeholder || '1, 2, 3'}
        />
      );

    case 'COLOR_PICKER':
      return (
        <TextField
          fullWidth
          type="color"
          label={field.label}
          value={strValue || '#000000'}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          InputLabelProps={{ shrink: true }}
        />
      );

    case 'IMAGE':
      return (
        <TextField
          fullWidth
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText || 'Image URL or file ID'}
          placeholder={field.placeholder || 'https://example.com/image.png'}
        />
      );

    case 'FILE':
      return (
        <TextField
          fullWidth
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText || 'File URL or file ID'}
          placeholder={field.placeholder || 'File reference'}
        />
      );

    case 'COUNTRY':
      return (
        <Autocomplete
          options={COUNTRIES}
          value={strValue || null}
          onChange={(_, newValue) => onChange(field.name, newValue || '')}
          renderInput={(params) => (
            <TextField
              {...params}
              label={field.label}
              required={field.required}
              error={!!error}
              helperText={error || field.helpText}
            />
          )}
        />
      );

    case 'ADDRESS':
      return (
        <TextField
          fullWidth
          multiline
          rows={3}
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText || 'Street, City, State, ZIP, Country'}
          placeholder={field.placeholder || 'Enter full address'}
        />
      );

    case 'LOCATION':
      return (
        <TextField
          fullWidth
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText || 'Latitude, Longitude'}
          placeholder={field.placeholder || '37.7749, -122.4194'}
        />
      );

    case 'WEEK':
      return (
        <TextField
          fullWidth
          type="week"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          InputLabelProps={{ shrink: true }}
        />
      );

    case 'HOUR':
      return (
        <TextField
          fullWidth
          type="time"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          InputLabelProps={{ shrink: true }}
        />
      );

    case 'TIME_TRACKING':
      return (
        <TextField
          fullWidth
          type="number"
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value === '' ? '' : Number(e.target.value))}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText || 'Duration in minutes'}
          placeholder={field.placeholder || '0'}
          inputProps={{ min: 0 }}
        />
      );

    case 'BUTTON':
      return (
        <TextField
          fullWidth
          label={field.label}
          value="Runtime action"
          disabled
          helperText="This button triggers an action at runtime"
        />
      );

    default:
      return (
        <TextField
          fullWidth
          label={field.label}
          value={strValue}
          onChange={(e) => onChange(field.name, e.target.value)}
          required={field.required}
          error={!!error}
          helperText={error || field.helpText}
          placeholder={field.placeholder || undefined}
          inputProps={{
            maxLength: field.maxLength ?? undefined,
          }}
        />
      );
  }
}

function getGridSize(fieldType: string): number {
  switch (fieldType) {
    case 'MULTI_LINE_TEXT':
    case 'RICH_TEXT':
    case 'ADDRESS':
    case 'TAGS':
    case 'MULTI_SELECT_PICKLIST':
      return 12;
    default:
      return 6;
  }
}
