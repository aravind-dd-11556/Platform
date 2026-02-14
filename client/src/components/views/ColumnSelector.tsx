import { useState } from 'react';
import {
  Box,
  Button,
  Checkbox,
  IconButton,
  List,
  ListItem,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Popover,
  Typography,
} from '@mui/material';
import {
  ViewColumn as ColumnsIcon,
  KeyboardArrowUp as UpIcon,
  KeyboardArrowDown as DownIcon,
} from '@mui/icons-material';
import type { FieldDefinition } from '@/types';

interface ColumnSelectorProps {
  fields: FieldDefinition[];
  selectedColumns: string[] | null;
  onChange: (columns: string[] | null) => void;
}

export default function ColumnSelector({
  fields,
  selectedColumns,
  onChange,
}: ColumnSelectorProps) {
  const [anchorEl, setAnchorEl] = useState<HTMLButtonElement | null>(null);

  const allFieldNames = fields.map((f) => f.name);
  const current = selectedColumns || allFieldNames;

  const toggle = (name: string) => {
    if (current.includes(name)) {
      const next = current.filter((c) => c !== name);
      onChange(next.length === allFieldNames.length ? null : next.length > 0 ? next : null);
    } else {
      const next = [...current, name];
      onChange(next.length === allFieldNames.length ? null : next);
    }
  };

  const moveUp = (name: string) => {
    const idx = current.indexOf(name);
    if (idx <= 0) return;
    const next = [...current];
    [next[idx - 1], next[idx]] = [next[idx], next[idx - 1]];
    onChange(next);
  };

  const moveDown = (name: string) => {
    const idx = current.indexOf(name);
    if (idx < 0 || idx >= current.length - 1) return;
    const next = [...current];
    [next[idx], next[idx + 1]] = [next[idx + 1], next[idx]];
    onChange(next);
  };

  const resetAll = () => onChange(null);

  const open = Boolean(anchorEl);

  return (
    <>
      <Button
        size="small"
        startIcon={<ColumnsIcon />}
        onClick={(e) => setAnchorEl(e.currentTarget)}
        variant={selectedColumns ? 'contained' : 'outlined'}
        color={selectedColumns ? 'primary' : 'inherit'}
      >
        Columns{selectedColumns ? ` (${selectedColumns.length})` : ''}
      </Button>

      <Popover
        open={open}
        anchorEl={anchorEl}
        onClose={() => setAnchorEl(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'left' }}
        slotProps={{ paper: { sx: { width: 300, maxHeight: 400 } } }}
      >
        <Box sx={{ p: 1, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <Typography variant="subtitle2">Visible Columns</Typography>
          <Button size="small" onClick={resetAll}>
            Reset to All
          </Button>
        </Box>
        <List dense disablePadding>
          {fields.map((f) => {
            const checked = current.includes(f.name);
            const idx = current.indexOf(f.name);
            return (
              <ListItem
                key={f.name}
                disablePadding
                secondaryAction={
                  checked && selectedColumns ? (
                    <Box>
                      <IconButton
                        edge="end"
                        size="small"
                        onClick={() => moveUp(f.name)}
                        disabled={idx <= 0}
                      >
                        <UpIcon fontSize="small" />
                      </IconButton>
                      <IconButton
                        edge="end"
                        size="small"
                        onClick={() => moveDown(f.name)}
                        disabled={idx >= current.length - 1}
                      >
                        <DownIcon fontSize="small" />
                      </IconButton>
                    </Box>
                  ) : undefined
                }
              >
                <ListItemButton dense onClick={() => toggle(f.name)}>
                  <ListItemIcon sx={{ minWidth: 36 }}>
                    <Checkbox edge="start" checked={checked} size="small" tabIndex={-1} />
                  </ListItemIcon>
                  <ListItemText primary={f.label} secondary={f.name} />
                </ListItemButton>
              </ListItem>
            );
          })}
        </List>
      </Popover>
    </>
  );
}
