import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, IconButton, Chip, CircularProgress, Alert,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, FormControl,
  InputLabel, Select, MenuItem, Table, TableBody, TableCell, TableContainer,
  TableHead, TableRow, Paper, Tooltip,
} from '@mui/material';
import {
  Add, Visibility, Delete, Refresh, ContentCopy, Science,
} from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { sandboxService } from '../../services/sandboxService';
import { SandboxResponse, SandboxCreateRequest } from '../../types';

const SandboxListPage: React.FC = () => {
  const navigate = useNavigate();
  const [sandboxes, setSandboxes] = useState<SandboxResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);

  const [newReq, setNewReq] = useState<SandboxCreateRequest>({
    sandboxType: 'DEVELOPMENT',
    sandboxName: '',
    sandboxSlug: '',
  });

  const loadData = async () => {
    try {
      setLoading(true);
      const list = await sandboxService.list();
      setSandboxes(list);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load sandboxes');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const handleCreate = async () => {
    if (!newReq.sandboxName.trim() || !newReq.sandboxSlug.trim()) return;
    try {
      setCreating(true);
      const created = await sandboxService.create(newReq);
      setCreateOpen(false);
      setNewReq({
        sandboxType: 'DEVELOPMENT',
        sandboxName: '',
        sandboxSlug: '',
      });
      navigate(`/admin/sandboxes/${created.id}`);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to create sandbox');
    } finally {
      setCreating(false);
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this sandbox? All data will be lost.')) return;
    try {
      await sandboxService.delete(id);
      setSandboxes(prev => prev.filter(s => s.id !== id));
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to delete');
    }
  };

  const handleReset = async (id: number) => {
    if (!window.confirm('Reset this sandbox? All data will be cleared.')) return;
    try {
      await sandboxService.reset(id);
      setError(null);
      Alert({ severity: 'success', children: 'Sandbox reset successfully' });
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to reset');
    }
  };

  const getTypeColor = (type: string) => {
    switch (type) {
      case 'DEVELOPMENT': return 'primary';
      case 'TESTING': return 'secondary';
      case 'STAGING': return 'warning';
      case 'DEMO': return 'info';
      default: return 'default';
    }
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Sandbox Management</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={() => setCreateOpen(true)}>
          New Sandbox
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {sandboxes.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <Science sx={{ fontSize: 64, color: 'text.disabled', mb: 2 }} />
          <Typography color="text.secondary">No sandboxes yet. Create one to get started.</Typography>
        </Box>
      ) : (
        <TableContainer component={Paper}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Sandbox Name</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Slug</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Last Reset</TableCell>
                <TableCell>Expires At</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {sandboxes.map(sandbox => (
                <TableRow key={sandbox.id} hover>
                  <TableCell>
                    <Typography variant="body2" fontWeight={500}>{sandbox.sandboxName}</Typography>
                  </TableCell>
                  <TableCell>
                    <Chip label={sandbox.sandboxType} size="small" color={getTypeColor(sandbox.sandboxType)} />
                  </TableCell>
                  <TableCell>
                    <Typography variant="caption" sx={{ fontFamily: 'monospace' }}>{sandbox.sandboxSlug}</Typography>
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={sandbox.isActive ? 'Active' : 'Inactive'}
                      size="small"
                      color={sandbox.isActive ? 'success' : 'default'}
                    />
                    {sandbox.autoResetEnabled && (
                      <Chip label="Auto-Reset" size="small" variant="outlined" sx={{ ml: 0.5 }} />
                    )}
                  </TableCell>
                  <TableCell>
                    {sandbox.lastResetAt ? new Date(sandbox.lastResetAt).toLocaleDateString() : 'Never'}
                  </TableCell>
                  <TableCell>
                    {sandbox.expiresAt ? new Date(sandbox.expiresAt).toLocaleDateString() : 'N/A'}
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="View Details">
                      <IconButton size="small" onClick={() => navigate(`/admin/sandboxes/${sandbox.id}`)}>
                        <Visibility fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Reset Sandbox">
                      <IconButton size="small" color="warning" onClick={() => handleReset(sandbox.id)}>
                        <Refresh fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Copy/Promote">
                      <IconButton size="small" onClick={() => navigate(`/admin/sandboxes/${sandbox.id}/promote`)}>
                        <ContentCopy fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Delete">
                      <IconButton size="small" color="error" onClick={() => handleDelete(sandbox.id)}>
                        <Delete fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Create Sandbox Dialog */}
      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Create Sandbox</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus fullWidth label="Sandbox Name" value={newReq.sandboxName}
            onChange={e => setNewReq({ ...newReq, sandboxName: e.target.value })}
            sx={{ mt: 1 }}
          />
          <TextField
            fullWidth label="Slug" value={newReq.sandboxSlug}
            onChange={e => setNewReq({ ...newReq, sandboxSlug: e.target.value })}
            helperText="URL-friendly identifier (e.g., dev-sandbox)"
            sx={{ mt: 2 }}
          />
          <FormControl fullWidth sx={{ mt: 2 }}>
            <InputLabel>Sandbox Type</InputLabel>
            <Select value={newReq.sandboxType} label="Sandbox Type"
              onChange={e => setNewReq({ ...newReq, sandboxType: e.target.value })}>
              <MenuItem value="DEVELOPMENT">Development</MenuItem>
              <MenuItem value="TESTING">Testing</MenuItem>
              <MenuItem value="STAGING">Staging</MenuItem>
              <MenuItem value="DEMO">Demo</MenuItem>
            </Select>
          </FormControl>
          <TextField
            fullWidth label="Expires In (Days)" type="number" value={newReq.expiresInDays || ''}
            onChange={e => setNewReq({ ...newReq, expiresInDays: Number(e.target.value) || undefined })}
            helperText="Leave empty for no expiration"
            sx={{ mt: 2 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate}
            disabled={creating || !newReq.sandboxName.trim() || !newReq.sandboxSlug.trim()}>
            {creating ? 'Creating...' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default SandboxListPage;
