import { useState } from 'react';
import {
  Box,
  Button,
  Collapse,
  FormControl,
  IconButton,
  InputLabel,
  MenuItem,
  Select,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import {
  Add as AddIcon,
  Close as CloseIcon,
  FilterList as FilterIcon,
} from '@mui/icons-material';
import type { FieldDefinition, FilterCondition, FilterConfig, FilterOperatorType } from '@/types';
import { FILTER_OPERATORS, NUMERIC_FIELD_TYPES } from '@/types';

interface FilterBuilderProps {
  fields: FieldDefinition[];
  value: FilterConfig | null;
  onChange: (filter: FilterConfig | null) => void;
  onApply: () => void;
  open: boolean;
  onToggle: () => void;
}

const emptyCondition = (): FilterCondition => ({
  field: '',
  op: 'EQUALS',
  value: '',
});

export default function FilterBuilder({
  fields,
  value,
  onChange,
  onApply,
  open,
  onToggle,
}: FilterBuilderProps) {
  const [conditions, setConditions] = useState<FilterCondition[]>(
    value?.conditions?.length ? value.conditions : [emptyCondition()]
  );
  const [logic, setLogic] = useState<'AND' | 'OR'>(value?.logic || 'AND');

  const isNumericField = (fieldName: string) => {
    const field = fields.find((f) => f.name === fieldName);
    return field ? NUMERIC_FIELD_TYPES.has(field.fieldType) : false;
  };

  const getOperators = (fieldName: string) => {
    const numeric = isNumericField(fieldName);
    return FILTER_OPERATORS.filter((op) => {
      if (numeric && op.textOnly) return false;
      if (!numeric && op.numOnly) return false;
      return true;
    });
  };

  const updateCondition = (index: number, patch: Partial<FilterCondition>) => {
    const updated = conditions.map((c, i) => (i === index ? { ...c, ...patch } : c));
    setConditions(updated);
  };

  const addCondition = () => {
    setConditions([...conditions, emptyCondition()]);
  };

  const removeCondition = (index: number) => {
    const updated = conditions.filter((_, i) => i !== index);
    setConditions(updated.length ? updated : [emptyCondition()]);
  };

  const handleApply = () => {
    const valid = conditions.filter((c) => c.field && c.op);
    if (valid.length === 0) {
      onChange(null);
    } else {
      onChange({ logic, conditions: valid });
    }
    onApply();
  };

  const handleClear = () => {
    setConditions([emptyCondition()]);
    setLogic('AND');
    onChange(null);
    onApply();
  };

  const needsValue = (op: FilterOperatorType) =>
    op !== 'IS_NULL' && op !== 'IS_NOT_NULL';

  return (
    <Box>
      <Button
        size="small"
        startIcon={<FilterIcon />}
        onClick={onToggle}
        variant={value ? 'contained' : 'outlined'}
        color={value ? 'primary' : 'inherit'}
      >
        Filter{value ? ` (${value.conditions.length})` : ''}
      </Button>

      <Collapse in={open}>
        <Box sx={{ mt: 1, p: 2, border: '1px solid', borderColor: 'divider', borderRadius: 1 }}>
          {conditions.length > 1 && (
            <Box sx={{ mb: 1.5 }}>
              <Typography variant="caption" sx={{ mr: 1 }}>
                Match
              </Typography>
              <ToggleButtonGroup
                size="small"
                value={logic}
                exclusive
                onChange={(_, v) => v && setLogic(v)}
              >
                <ToggleButton value="AND">All (AND)</ToggleButton>
                <ToggleButton value="OR">Any (OR)</ToggleButton>
              </ToggleButtonGroup>
            </Box>
          )}

          {conditions.map((cond, idx) => (
            <Box key={idx} sx={{ display: 'flex', gap: 1, mb: 1, alignItems: 'center' }}>
              <FormControl size="small" sx={{ minWidth: 150 }}>
                <InputLabel>Field</InputLabel>
                <Select
                  value={cond.field}
                  label="Field"
                  onChange={(e) => updateCondition(idx, { field: e.target.value, op: 'EQUALS', value: '' })}
                >
                  {fields.map((f) => (
                    <MenuItem key={f.name} value={f.name}>
                      {f.label}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>

              <FormControl size="small" sx={{ minWidth: 140 }}>
                <InputLabel>Operator</InputLabel>
                <Select
                  value={cond.op}
                  label="Operator"
                  onChange={(e) => updateCondition(idx, { op: e.target.value as FilterOperatorType })}
                >
                  {getOperators(cond.field).map((op) => (
                    <MenuItem key={op.value} value={op.value}>
                      {op.label}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>

              {needsValue(cond.op) && (
                <TextField
                  size="small"
                  placeholder={cond.op === 'IN' ? 'val1|val2|val3' : 'Value'}
                  value={cond.value || ''}
                  onChange={(e) => updateCondition(idx, { value: e.target.value })}
                  sx={{ minWidth: 140 }}
                />
              )}

              <IconButton size="small" onClick={() => removeCondition(idx)}>
                <CloseIcon fontSize="small" />
              </IconButton>
            </Box>
          ))}

          <Box sx={{ display: 'flex', gap: 1, mt: 1.5 }}>
            <Button size="small" startIcon={<AddIcon />} onClick={addCondition}>
              Add condition
            </Button>
            <Box sx={{ flexGrow: 1 }} />
            <Button size="small" onClick={handleClear}>
              Clear
            </Button>
            <Button size="small" variant="contained" onClick={handleApply}>
              Apply
            </Button>
          </Box>
        </Box>
      </Collapse>
    </Box>
  );
}
