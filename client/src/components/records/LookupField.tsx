import { useState, useEffect, useCallback } from 'react';
import { Autocomplete, TextField, CircularProgress } from '@mui/material';
import { useAppSelector } from '@/store/hooks';
import { recordService } from '@/services/recordService';

interface LookupOption {
  id: number;
  label: string;
}

interface LookupFieldProps {
  lookupEntityName: string;
  lookupFieldName: string;
  value: unknown;
  onChange: (name: string, value: unknown) => void;
  fieldName: string;
  label: string;
  required?: boolean;
  error?: string;
  displayValue?: string;
}

export default function LookupField({
  lookupEntityName,
  lookupFieldName,
  value,
  onChange,
  fieldName,
  label,
  required,
  error,
  displayValue,
}: LookupFieldProps) {
  const [options, setOptions] = useState<LookupOption[]>([]);
  const [loading, setLoading] = useState(false);
  const [inputValue, setInputValue] = useState('');
  const [selectedOption, setSelectedOption] = useState<LookupOption | null>(null);

  const { entities } = useAppSelector((state) => state.entities);

  // Find target entity ID from entity name
  const targetEntity = entities.find(
    (e) => e.name.toLowerCase() === lookupEntityName?.toLowerCase()
  );

  // Initialize selected option from value + displayValue
  useEffect(() => {
    if (value && typeof value === 'number') {
      setSelectedOption({
        id: value,
        label: displayValue || `Record #${value}`,
      });
    } else {
      setSelectedOption(null);
    }
  }, [value, displayValue]);

  const fetchOptions = useCallback(
    async (search: string) => {
      if (!targetEntity) return;
      setLoading(true);
      try {
        const filter = search && lookupFieldName
          ? `${lookupFieldName}:${search}`
          : undefined;
        const response = await recordService.getRecords(targetEntity.id, 0, 20, 'id', 'asc', filter);
        const records = response.data || [];
        const mapped: LookupOption[] = records.map((r) => ({
          id: r.id as number,
          label: (r[lookupFieldName] as string) || `Record #${r.id}`,
        }));
        setOptions(mapped);
      } catch {
        setOptions([]);
      } finally {
        setLoading(false);
      }
    },
    [targetEntity, lookupFieldName]
  );

  // Debounced search
  useEffect(() => {
    const timer = setTimeout(() => {
      if (targetEntity) {
        fetchOptions(inputValue);
      }
    }, 300);
    return () => clearTimeout(timer);
  }, [inputValue, fetchOptions, targetEntity]);

  return (
    <Autocomplete
      options={options}
      value={selectedOption}
      loading={loading}
      getOptionLabel={(opt) => opt.label}
      isOptionEqualToValue={(opt, val) => opt.id === val.id}
      onInputChange={(_e, newInput) => setInputValue(newInput)}
      onChange={(_e, newValue) => {
        setSelectedOption(newValue);
        onChange(fieldName, newValue ? newValue.id : null);
      }}
      renderInput={(params) => (
        <TextField
          {...params}
          label={label}
          required={required}
          error={!!error}
          helperText={error || (!targetEntity ? `Entity "${lookupEntityName}" not found` : undefined)}
          InputProps={{
            ...params.InputProps,
            endAdornment: (
              <>
                {loading ? <CircularProgress color="inherit" size={20} /> : null}
                {params.InputProps.endAdornment}
              </>
            ),
          }}
        />
      )}
    />
  );
}
