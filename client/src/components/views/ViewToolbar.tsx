import { useState } from 'react';
import {
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  InputLabel,
  MenuItem,
  Select,
  TextField,
} from '@mui/material';
import { Save as SaveIcon, Add as AddIcon } from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { createView, updateView, setActiveView } from '@/store/viewSlice';
import type { FieldDefinition, FilterConfig, ViewCreateRequest } from '@/types';
import FilterBuilder from './FilterBuilder';
import ColumnSelector from './ColumnSelector';

const VIEW_TYPES = ['SHEET', 'KANBAN', 'CALENDAR', 'TIMELINE', 'GALLERY', 'CHART'] as const;

interface ViewToolbarProps {
  entityId: number;
  fields: FieldDefinition[];
  activeFilter: FilterConfig | null;
  activeColumns: string[] | null;
  onFilterChange: (filter: FilterConfig | null) => void;
  onColumnsChange: (columns: string[] | null) => void;
  onApply: () => void;
}

export default function ViewToolbar({
  entityId,
  fields,
  activeFilter,
  activeColumns,
  onFilterChange,
  onColumnsChange,
  onApply,
}: ViewToolbarProps) {
  const dispatch = useAppDispatch();
  const { views, activeViewId } = useAppSelector((state) => state.views);

  const [filterOpen, setFilterOpen] = useState(false);
  const [createDialogOpen, setCreateDialogOpen] = useState(false);
  const [newViewName, setNewViewName] = useState('');
  const [saveAsMode, setSaveAsMode] = useState(false);
  const [newViewType, setNewViewType] = useState<string>('SHEET');
  const [newViewConfig, setNewViewConfig] = useState<Record<string, any>>({});

  const handleViewChange = (viewId: number | '') => {
    if (viewId === '') {
      dispatch(setActiveView(null));
      onFilterChange(null);
      onColumnsChange(null);
      onApply();
      return;
    }
    dispatch(setActiveView(viewId));
    const view = views.find((v) => v.id === viewId);
    if (view) {
      onFilterChange(view.filter || null);
      onColumnsChange(view.columns || null);
      onApply();
    }
  };

  const handleSave = async () => {
    if (!activeViewId) return;
    await dispatch(
      updateView({
        id: activeViewId,
        request: {
          columns: activeColumns || undefined,
          filter: activeFilter || undefined,
        },
      })
    );
  };

  const handleSaveAs = () => {
    setSaveAsMode(true);
    setNewViewName('');
    setNewViewType('SHEET');
    setNewViewConfig({});
    setCreateDialogOpen(true);
  };

  const handleCreate = () => {
    setSaveAsMode(false);
    setNewViewName('');
    setNewViewType('SHEET');
    setNewViewConfig({});
    setCreateDialogOpen(true);
  };

  const handleCreateSubmit = async () => {
    if (!newViewName.trim()) return;
    const request: ViewCreateRequest = {
      name: newViewName.trim(),
      viewType: newViewType,
      entityDefinitionId: entityId,
      columns: activeColumns || undefined,
      filter: activeFilter || undefined,
      config: Object.keys(newViewConfig).length > 0 ? newViewConfig : undefined,
      isPublic: true,
    };
    const result = await dispatch(createView(request)).unwrap();
    dispatch(setActiveView(result.id));
    setCreateDialogOpen(false);
  };

  const viewTypeLabel = (type: string) =>
    type.charAt(0) + type.slice(1).toLowerCase().replace(/_/g, ' ');

  return (
    <Box sx={{ display: 'flex', gap: 1, alignItems: 'flex-start', flexWrap: 'wrap', mb: 2 }}>
      <FormControl size="small" sx={{ minWidth: 180 }}>
        <InputLabel>View</InputLabel>
        <Select
          value={activeViewId || ''}
          label="View"
          onChange={(e) => handleViewChange(e.target.value as number | '')}
        >
          <MenuItem value="">All Records</MenuItem>
          {views.map((v) => (
            <MenuItem key={v.id} value={v.id}>
              {v.name}
              {v.viewType && v.viewType !== 'SHEET' ? ` (${viewTypeLabel(v.viewType)})` : ''}
              {v.isDefault ? ' *' : ''}
            </MenuItem>
          ))}
        </Select>
      </FormControl>

      <FilterBuilder
        fields={fields}
        value={activeFilter}
        onChange={onFilterChange}
        onApply={onApply}
        open={filterOpen}
        onToggle={() => setFilterOpen(!filterOpen)}
      />

      <ColumnSelector
        fields={fields}
        selectedColumns={activeColumns}
        onChange={onColumnsChange}
      />

      <Box sx={{ flexGrow: 1 }} />

      {activeViewId && (
        <Button size="small" startIcon={<SaveIcon />} onClick={handleSave}>
          Save
        </Button>
      )}

      <Button size="small" onClick={handleSaveAs}>
        Save As
      </Button>

      <Button size="small" startIcon={<AddIcon />} onClick={handleCreate}>
        New View
      </Button>

      <Dialog open={createDialogOpen} onClose={() => setCreateDialogOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>{saveAsMode ? 'Save View As' : 'Create View'}</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus
            fullWidth
            label="View Name"
            value={newViewName}
            onChange={(e) => setNewViewName(e.target.value)}
            sx={{ mt: 1 }}
            onKeyDown={(e) => e.key === 'Enter' && handleCreateSubmit()}
          />
          <FormControl fullWidth sx={{ mt: 2 }}>
            <InputLabel>View Type</InputLabel>
            <Select
              value={newViewType}
              label="View Type"
              onChange={(e) => { setNewViewType(e.target.value); setNewViewConfig({}); }}
            >
              {VIEW_TYPES.map((type) => (
                <MenuItem key={type} value={type}>{viewTypeLabel(type)}</MenuItem>
              ))}
            </Select>
          </FormControl>

          {newViewType === 'KANBAN' && (
            <FormControl fullWidth sx={{ mt: 2 }}>
              <InputLabel>Group By Field</InputLabel>
              <Select
                value={newViewConfig.groupByField || ''}
                label="Group By Field"
                onChange={(e) => setNewViewConfig({ ...newViewConfig, groupByField: e.target.value })}
              >
                {fields.filter((f) => ['PICKLIST', 'STATUS'].includes(f.fieldType)).map((f) => (
                  <MenuItem key={f.name} value={f.name}>{f.label}</MenuItem>
                ))}
              </Select>
            </FormControl>
          )}

          {(newViewType === 'CALENDAR' || newViewType === 'TIMELINE') && (
            <>
              <FormControl fullWidth sx={{ mt: 2 }}>
                <InputLabel>Date Field</InputLabel>
                <Select
                  value={newViewConfig.startDateField || ''}
                  label="Date Field"
                  onChange={(e) => setNewViewConfig({ ...newViewConfig, startDateField: e.target.value })}
                >
                  {fields.filter((f) => ['DATE', 'DATE_TIME'].includes(f.fieldType)).map((f) => (
                    <MenuItem key={f.name} value={f.name}>{f.label}</MenuItem>
                  ))}
                </Select>
              </FormControl>
              <FormControl fullWidth sx={{ mt: 2 }}>
                <InputLabel>Title Field (optional)</InputLabel>
                <Select
                  value={newViewConfig.titleField || ''}
                  label="Title Field (optional)"
                  onChange={(e) => setNewViewConfig({ ...newViewConfig, titleField: e.target.value })}
                >
                  <MenuItem value="">None</MenuItem>
                  {fields.filter((f) => f.fieldType === 'TEXT').map((f) => (
                    <MenuItem key={f.name} value={f.name}>{f.label}</MenuItem>
                  ))}
                </Select>
              </FormControl>
            </>
          )}

          {newViewType === 'GALLERY' && (
            <>
              <FormControl fullWidth sx={{ mt: 2 }}>
                <InputLabel>Title Field (optional)</InputLabel>
                <Select
                  value={newViewConfig.titleField || ''}
                  label="Title Field (optional)"
                  onChange={(e) => setNewViewConfig({ ...newViewConfig, titleField: e.target.value })}
                >
                  <MenuItem value="">None</MenuItem>
                  {fields.filter((f) => f.fieldType === 'TEXT').map((f) => (
                    <MenuItem key={f.name} value={f.name}>{f.label}</MenuItem>
                  ))}
                </Select>
              </FormControl>
              <FormControl fullWidth sx={{ mt: 2 }}>
                <InputLabel>Image Field (optional)</InputLabel>
                <Select
                  value={newViewConfig.imageField || ''}
                  label="Image Field (optional)"
                  onChange={(e) => setNewViewConfig({ ...newViewConfig, imageField: e.target.value })}
                >
                  <MenuItem value="">None</MenuItem>
                  {fields.filter((f) => f.fieldType === 'IMAGE' || f.fieldType === 'URL').map((f) => (
                    <MenuItem key={f.name} value={f.name}>{f.label}</MenuItem>
                  ))}
                </Select>
              </FormControl>
            </>
          )}

          {newViewType === 'CHART' && (
            <>
              <FormControl fullWidth sx={{ mt: 2 }}>
                <InputLabel>Chart Type</InputLabel>
                <Select
                  value={newViewConfig.chartType || 'bar'}
                  label="Chart Type"
                  onChange={(e) => setNewViewConfig({ ...newViewConfig, chartType: e.target.value })}
                >
                  <MenuItem value="bar">Bar</MenuItem>
                  <MenuItem value="line">Line</MenuItem>
                  <MenuItem value="pie">Pie</MenuItem>
                </Select>
              </FormControl>
              <FormControl fullWidth sx={{ mt: 2 }}>
                <InputLabel>Group By (X-Axis)</InputLabel>
                <Select
                  value={newViewConfig.xAxisField || ''}
                  label="Group By (X-Axis)"
                  onChange={(e) => setNewViewConfig({ ...newViewConfig, xAxisField: e.target.value })}
                >
                  {fields.map((f) => (
                    <MenuItem key={f.name} value={f.name}>{f.label}</MenuItem>
                  ))}
                </Select>
              </FormControl>
              <FormControl fullWidth sx={{ mt: 2 }}>
                <InputLabel>Metric (Y-Axis, optional)</InputLabel>
                <Select
                  value={newViewConfig.yAxisField || ''}
                  label="Metric (Y-Axis, optional)"
                  onChange={(e) => setNewViewConfig({ ...newViewConfig, yAxisField: e.target.value })}
                >
                  <MenuItem value="">Count</MenuItem>
                  {fields.filter((f) => ['NUMBER', 'DECIMAL', 'CURRENCY', 'PERCENT'].includes(f.fieldType)).map((f) => (
                    <MenuItem key={f.name} value={f.name}>{f.label}</MenuItem>
                  ))}
                </Select>
              </FormControl>
            </>
          )}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreateSubmit} disabled={!newViewName.trim()}>
            {saveAsMode ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
