import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, TextField, Switch, FormControlLabel, Paper, Grid,
  IconButton, Dialog, DialogTitle, DialogContent, DialogActions,
  Select, MenuItem, FormControl, InputLabel, CircularProgress, Alert, Divider,
} from '@mui/material';
import { ArrowBack, Add, Delete, Save } from '@mui/icons-material';
import { useParams, useNavigate } from 'react-router-dom';
import { dashboardService } from '../../services/dashboardService';
import { DashboardResponse, WidgetConfig, EntityDefinition } from '../../types';
import api from '../../services/api';
import { ApiResponse } from '../../types';

const DashboardEditPage: React.FC = () => {
  const { dashboardId } = useParams<{ dashboardId: string }>();
  const navigate = useNavigate();
  const id = Number(dashboardId);

  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [isPublic, setIsPublic] = useState(false);
  const [widgets, setWidgets] = useState<WidgetConfig[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [entities, setEntities] = useState<EntityDefinition[]>([]);
  const [fields, setFields] = useState<Record<number, { name: string; label: string; fieldType: string }[]>>({});
  const [widgetDialogOpen, setWidgetDialogOpen] = useState(false);
  const [editingWidget, setEditingWidget] = useState<WidgetConfig | null>(null);

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true);
        const [db, entRes] = await Promise.all([
          dashboardService.get(id),
          api.get<ApiResponse<{ content: EntityDefinition[] }>>('/meta/entities?page=0&size=100')
            .then(r => r.data.data),
        ]);
        setDashboard(db);
        setName(db.name);
        setDescription(db.description || '');
        setIsPublic(db.isPublic);
        setWidgets(db.widgets || []);
        const entList = Array.isArray(entRes) ? entRes : entRes.content || [];
        setEntities(entList);
      } catch (err) {
        setError((err as { message?: string })?.message || 'Failed to load');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [dashboardId]);

  const loadFieldsForEntity = async (entityId: number) => {
    if (fields[entityId]) return;
    try {
      const res = await api.get<ApiResponse<{ name: string; label: string; fieldType: string }[]>>(
        `/meta/entities/${entityId}/fields`
      );
      setFields(prev => ({ ...prev, [entityId]: res.data.data }));
    } catch { /* ignore */ }
  };

  const handleSave = async () => {
    try {
      setSaving(true);
      await dashboardService.update(id, { name, description, isPublic, widgets });
      navigate(`/admin/dashboards/${id}`);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to save');
    } finally {
      setSaving(false);
    }
  };

  const openAddWidget = () => {
    setEditingWidget({
      id: crypto.randomUUID(), title: '', type: 'CHART', entityId: 0,
      chartType: 'BAR', metric: 'COUNT', width: 6, height: 300,
    });
    setWidgetDialogOpen(true);
  };

  const openEditWidget = (w: WidgetConfig) => {
    setEditingWidget({ ...w });
    if (w.entityId) loadFieldsForEntity(w.entityId);
    setWidgetDialogOpen(true);
  };

  const handleSaveWidget = () => {
    if (!editingWidget || !editingWidget.title || !editingWidget.entityId) return;
    setWidgets(prev => {
      const idx = prev.findIndex(w => w.id === editingWidget.id);
      if (idx >= 0) {
        const updated = [...prev];
        updated[idx] = editingWidget;
        return updated;
      }
      return [...prev, editingWidget];
    });
    setWidgetDialogOpen(false);
    setEditingWidget(null);
  };

  const handleDeleteWidget = (widgetId: string) => {
    setWidgets(prev => prev.filter(w => w.id !== widgetId));
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!dashboard) return <Alert severity="error" sx={{ m: 3 }}>Dashboard not found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
          <IconButton onClick={() => navigate(`/admin/dashboards/${id}`)}><ArrowBack /></IconButton>
          <Typography variant="h5">Edit Dashboard</Typography>
        </Box>
        <Button variant="contained" startIcon={<Save />} onClick={handleSave} disabled={saving}>
          {saving ? 'Saving...' : 'Save'}
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Paper sx={{ p: 3, mb: 3 }}>
        <Grid container spacing={2}>
          <Grid item xs={12} sm={6}>
            <TextField fullWidth label="Name" value={name} onChange={e => setName(e.target.value)} />
          </Grid>
          <Grid item xs={12} sm={6}>
            <FormControlLabel
              control={<Switch checked={isPublic} onChange={e => setIsPublic(e.target.checked)} />}
              label="Public"
            />
          </Grid>
          <Grid item xs={12}>
            <TextField fullWidth label="Description" value={description}
              onChange={e => setDescription(e.target.value)} multiline rows={2} />
          </Grid>
        </Grid>
      </Paper>

      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
        <Typography variant="h6">Widgets ({widgets.length})</Typography>
        <Button variant="outlined" startIcon={<Add />} onClick={openAddWidget}>Add Widget</Button>
      </Box>

      {widgets.length === 0 ? (
        <Paper sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">No widgets yet. Click "Add Widget" to create one.</Typography>
        </Paper>
      ) : (
        <Grid container spacing={2}>
          {widgets.map(w => (
            <Grid item xs={12} sm={6} md={4} key={w.id}>
              <Paper sx={{ p: 2 }}>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start' }}>
                  <Box>
                    <Typography variant="subtitle1">{w.title || 'Untitled'}</Typography>
                    <Typography variant="caption" color="text.secondary">
                      {w.type} {w.type === 'CHART' ? `(${w.chartType})` : ''} — {w.metric}
                    </Typography>
                  </Box>
                  <Box>
                    <Button size="small" onClick={() => openEditWidget(w)}>Edit</Button>
                    <IconButton size="small" color="error" onClick={() => handleDeleteWidget(w.id)}>
                      <Delete fontSize="small" />
                    </IconButton>
                  </Box>
                </Box>
              </Paper>
            </Grid>
          ))}
        </Grid>
      )}

      <Dialog open={widgetDialogOpen} onClose={() => setWidgetDialogOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>{editingWidget && widgets.find(w => w.id === editingWidget.id) ? 'Edit Widget' : 'Add Widget'}</DialogTitle>
        <DialogContent>
          {editingWidget && (
            <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2, mt: 1 }}>
              <TextField fullWidth label="Title" value={editingWidget.title}
                onChange={e => setEditingWidget({ ...editingWidget, title: e.target.value })} />

              <FormControl fullWidth>
                <InputLabel>Type</InputLabel>
                <Select value={editingWidget.type} label="Type"
                  onChange={e => setEditingWidget({ ...editingWidget, type: e.target.value as WidgetConfig['type'] })}>
                  <MenuItem value="CHART">Chart</MenuItem>
                  <MenuItem value="KPI">KPI</MenuItem>
                  <MenuItem value="TABLE">Table</MenuItem>
                </Select>
              </FormControl>

              {editingWidget.type === 'CHART' && (
                <FormControl fullWidth>
                  <InputLabel>Chart Type</InputLabel>
                  <Select value={editingWidget.chartType || 'BAR'} label="Chart Type"
                    onChange={e => setEditingWidget({ ...editingWidget, chartType: e.target.value as WidgetConfig['chartType'] })}>
                    <MenuItem value="BAR">Bar</MenuItem>
                    <MenuItem value="LINE">Line</MenuItem>
                    <MenuItem value="PIE">Pie</MenuItem>
                  </Select>
                </FormControl>
              )}

              <FormControl fullWidth>
                <InputLabel>Entity</InputLabel>
                <Select value={editingWidget.entityId || ''} label="Entity"
                  onChange={e => {
                    const eid = Number(e.target.value);
                    setEditingWidget({ ...editingWidget, entityId: eid, metricField: undefined, groupByField: undefined });
                    loadFieldsForEntity(eid);
                  }}>
                  {entities.map(ent => (
                    <MenuItem key={ent.id} value={ent.id}>{ent.label || ent.name}</MenuItem>
                  ))}
                </Select>
              </FormControl>

              <FormControl fullWidth>
                <InputLabel>Metric</InputLabel>
                <Select value={editingWidget.metric || 'COUNT'} label="Metric"
                  onChange={e => setEditingWidget({ ...editingWidget, metric: e.target.value })}>
                  {['COUNT', 'SUM', 'AVG', 'MAX', 'MIN'].map(m => (
                    <MenuItem key={m} value={m}>{m}</MenuItem>
                  ))}
                </Select>
              </FormControl>

              {editingWidget.metric !== 'COUNT' && editingWidget.entityId > 0 && fields[editingWidget.entityId] && (
                <FormControl fullWidth>
                  <InputLabel>Metric Field</InputLabel>
                  <Select value={editingWidget.metricField || ''} label="Metric Field"
                    onChange={e => setEditingWidget({ ...editingWidget, metricField: e.target.value })}>
                    <MenuItem value="">None</MenuItem>
                    {fields[editingWidget.entityId]?.map(f => (
                      <MenuItem key={f.name} value={f.name}>{f.label || f.name}</MenuItem>
                    ))}
                  </Select>
                </FormControl>
              )}

              {editingWidget.entityId > 0 && fields[editingWidget.entityId] && (
                <FormControl fullWidth>
                  <InputLabel>Group By Field</InputLabel>
                  <Select value={editingWidget.groupByField || ''} label="Group By Field"
                    onChange={e => setEditingWidget({ ...editingWidget, groupByField: e.target.value || undefined })}>
                    <MenuItem value="">None</MenuItem>
                    {fields[editingWidget.entityId]?.map(f => (
                      <MenuItem key={f.name} value={f.name}>{f.label || f.name}</MenuItem>
                    ))}
                  </Select>
                </FormControl>
              )}

              <Divider />
              <Grid container spacing={2}>
                <Grid item xs={6}>
                  <TextField fullWidth label="Grid Width (1-12)" type="number"
                    value={editingWidget.width || 6}
                    onChange={e => setEditingWidget({ ...editingWidget, width: Number(e.target.value) })}
                    InputProps={{ inputProps: { min: 1, max: 12 } }} />
                </Grid>
              </Grid>
            </Box>
          )}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setWidgetDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSaveWidget}
            disabled={!editingWidget?.title || !editingWidget?.entityId}>
            Save Widget
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default DashboardEditPage;
