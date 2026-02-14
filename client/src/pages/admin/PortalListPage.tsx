import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, IconButton, Chip, CircularProgress, Alert,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, FormControl,
  InputLabel, Select, MenuItem, Table, TableBody, TableCell, TableContainer,
  TableHead, TableRow, Paper, Tooltip,
} from '@mui/material';
import {
  Add, Edit, Delete, Visibility, Public,
} from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { portalService } from '../../services/portalService';
import { PortalResponse, PortalCreateRequest } from '../../types';

const PortalListPage: React.FC = () => {
  const navigate = useNavigate();
  const [portals, setPortals] = useState<PortalResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);

  const [newReq, setNewReq] = useState<PortalCreateRequest>({
    portalType: 'CUSTOMER',
    portalName: '',
    portalSlug: '',
  });

  const loadData = async () => {
    try {
      setLoading(true);
      const list = await portalService.list();
      setPortals(list);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load portals');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const handleCreate = async () => {
    if (!newReq.portalName.trim() || !newReq.portalSlug.trim()) return;
    try {
      setCreating(true);
      const created = await portalService.create(newReq);
      setCreateOpen(false);
      setNewReq({
        portalType: 'CUSTOMER',
        portalName: '',
        portalSlug: '',
      });
      navigate(`/admin/portals/${created.id}`);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to create portal');
    } finally {
      setCreating(false);
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this portal? All user access will be removed.')) return;
    try {
      await portalService.delete(id);
      setPortals(prev => prev.filter(p => p.id !== id));
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to delete');
    }
  };

  const getTypeColor = (type: string) => {
    switch (type) {
      case 'CUSTOMER': return 'primary';
      case 'PARTNER': return 'secondary';
      case 'ADMIN': return 'error';
      case 'DEVELOPER': return 'info';
      case 'VENDOR': return 'warning';
      default: return 'default';
    }
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Portal Management</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={() => setCreateOpen(true)}>
          New Portal
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {portals.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <Public sx={{ fontSize: 64, color: 'text.disabled', mb: 2 }} />
          <Typography color="text.secondary">No portals yet. Create one to get started.</Typography>
        </Box>
      ) : (
        <TableContainer component={Paper}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Portal Name</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Slug</TableCell>
                <TableCell>Custom Domain</TableCell>
                <TableCell>Status</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {portals.map(portal => (
                <TableRow key={portal.id} hover>
                  <TableCell>
                    <Typography variant="body2" fontWeight={500}>{portal.portalName}</Typography>
                  </TableCell>
                  <TableCell>
                    <Chip label={portal.portalType} size="small" color={getTypeColor(portal.portalType)} />
                  </TableCell>
                  <TableCell>
                    <Typography variant="caption" sx={{ fontFamily: 'monospace' }}>{portal.portalSlug}</Typography>
                  </TableCell>
                  <TableCell>
                    {portal.customDomain || <Typography variant="caption" color="text.secondary">None</Typography>}
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={portal.isActive ? 'Active' : 'Inactive'}
                      size="small"
                      color={portal.isActive ? 'success' : 'default'}
                    />
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="View Details">
                      <IconButton size="small" onClick={() => navigate(`/admin/portals/${portal.id}`)}>
                        <Visibility fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Edit">
                      <IconButton size="small" onClick={() => navigate(`/admin/portals/${portal.id}/edit`)}>
                        <Edit fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Delete">
                      <IconButton size="small" color="error" onClick={() => handleDelete(portal.id)}>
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

      {/* Create Portal Dialog */}
      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Create Portal</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus fullWidth label="Portal Name" value={newReq.portalName}
            onChange={e => setNewReq({ ...newReq, portalName: e.target.value })}
            sx={{ mt: 1 }}
          />
          <TextField
            fullWidth label="Slug" value={newReq.portalSlug}
            onChange={e => setNewReq({ ...newReq, portalSlug: e.target.value })}
            helperText="URL-friendly identifier (e.g., customer-portal)"
            sx={{ mt: 2 }}
          />
          <FormControl fullWidth sx={{ mt: 2 }}>
            <InputLabel>Portal Type</InputLabel>
            <Select value={newReq.portalType} label="Portal Type"
              onChange={e => setNewReq({ ...newReq, portalType: e.target.value })}>
              <MenuItem value="CUSTOMER">Customer</MenuItem>
              <MenuItem value="PARTNER">Partner</MenuItem>
              <MenuItem value="ADMIN">Admin</MenuItem>
              <MenuItem value="DEVELOPER">Developer</MenuItem>
              <MenuItem value="VENDOR">Vendor</MenuItem>
            </Select>
          </FormControl>
          <TextField
            fullWidth label="Custom Domain (optional)" value={newReq.customDomain || ''}
            onChange={e => setNewReq({ ...newReq, customDomain: e.target.value || undefined })}
            helperText="e.g., portal.example.com"
            sx={{ mt: 2 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate}
            disabled={creating || !newReq.portalName.trim() || !newReq.portalSlug.trim()}>
            {creating ? 'Creating...' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default PortalListPage;
