import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Card, CardContent, CardActions, Grid, Chip, IconButton,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, Switch, FormControlLabel,
  CircularProgress, Alert,
} from '@mui/material';
import { Add, Edit, Delete, Dashboard as DashboardIcon, Public, Lock } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { dashboardService } from '../../services/dashboardService';
import { DashboardResponse } from '../../types';

const DashboardListPage: React.FC = () => {
  const navigate = useNavigate();
  const [dashboards, setDashboards] = useState<DashboardResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [newName, setNewName] = useState('');
  const [newDesc, setNewDesc] = useState('');
  const [newPublic, setNewPublic] = useState(false);
  const [creating, setCreating] = useState(false);

  const loadDashboards = async () => {
    try {
      setLoading(true);
      const data = await dashboardService.list();
      setDashboards(data);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load dashboards');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadDashboards(); }, []);

  const handleCreate = async () => {
    if (!newName.trim()) return;
    try {
      setCreating(true);
      const created = await dashboardService.create({
        name: newName, description: newDesc, isPublic: newPublic, widgets: [],
      });
      setCreateOpen(false);
      setNewName(''); setNewDesc(''); setNewPublic(false);
      navigate(`/admin/dashboards/${created.id}/edit`);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to create dashboard');
    } finally {
      setCreating(false);
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this dashboard?')) return;
    try {
      await dashboardService.delete(id);
      setDashboards(prev => prev.filter(d => d.id !== id));
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to delete');
    }
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Dashboards</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={() => setCreateOpen(true)}>
          New Dashboard
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {dashboards.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <DashboardIcon sx={{ fontSize: 64, color: 'text.disabled', mb: 2 }} />
          <Typography color="text.secondary">No dashboards yet. Create one to get started.</Typography>
        </Box>
      ) : (
        <Grid container spacing={2}>
          {dashboards.map(d => (
            <Grid item xs={12} sm={6} md={4} key={d.id}>
              <Card
                sx={{ cursor: 'pointer', '&:hover': { boxShadow: 4 } }}
                onClick={() => navigate(`/admin/dashboards/${d.id}`)}
              >
                <CardContent>
                  <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start' }}>
                    <Typography variant="h6" noWrap>{d.name}</Typography>
                    <Chip
                      icon={d.isPublic ? <Public fontSize="small" /> : <Lock fontSize="small" />}
                      label={d.isPublic ? 'Public' : 'Private'}
                      size="small"
                      variant="outlined"
                    />
                  </Box>
                  {d.description && (
                    <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }} noWrap>
                      {d.description}
                    </Typography>
                  )}
                  <Typography variant="caption" color="text.secondary" sx={{ mt: 1, display: 'block' }}>
                    {d.widgets?.length || 0} widget{(d.widgets?.length || 0) !== 1 ? 's' : ''}
                  </Typography>
                </CardContent>
                <CardActions onClick={e => e.stopPropagation()}>
                  <IconButton size="small" onClick={() => navigate(`/admin/dashboards/${d.id}/edit`)}>
                    <Edit fontSize="small" />
                  </IconButton>
                  <IconButton size="small" color="error" onClick={() => handleDelete(d.id)}>
                    <Delete fontSize="small" />
                  </IconButton>
                </CardActions>
              </Card>
            </Grid>
          ))}
        </Grid>
      )}

      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Create Dashboard</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus fullWidth label="Name" value={newName}
            onChange={e => setNewName(e.target.value)} sx={{ mt: 1 }}
          />
          <TextField
            fullWidth label="Description" value={newDesc} multiline rows={2}
            onChange={e => setNewDesc(e.target.value)} sx={{ mt: 2 }}
          />
          <FormControlLabel
            control={<Switch checked={newPublic} onChange={e => setNewPublic(e.target.checked)} />}
            label="Public" sx={{ mt: 1 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate} disabled={creating || !newName.trim()}>
            {creating ? 'Creating...' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default DashboardListPage;
