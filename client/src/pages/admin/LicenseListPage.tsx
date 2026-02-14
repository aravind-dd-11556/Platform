import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, IconButton, Chip, CircularProgress, Alert,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, FormControl,
  InputLabel, Select, MenuItem, Table, TableBody, TableCell, TableContainer,
  TableHead, TableRow, Paper, Tooltip,
} from '@mui/material';
import {
  Add, Visibility, CheckCircle, Block, Cancel, Verified,
} from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { licenseService } from '../../services/licenseService';
import { LicenseResponse, LicenseCreateRequest } from '../../types';

const LicenseListPage: React.FC = () => {
  const navigate = useNavigate();
  const [licenses, setLicenses] = useState<LicenseResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);

  const [newReq, setNewReq] = useState<LicenseCreateRequest>({
    licenseType: 'SUBSCRIPTION',
    subscriptionTier: 'STARTER',
    startDate: new Date().toISOString(),
  });

  const loadData = async () => {
    try {
      setLoading(true);
      const list = await licenseService.list();
      setLicenses(list);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load licenses');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const handleCreate = async () => {
    try {
      setCreating(true);
      const created = await licenseService.create(newReq);
      setCreateOpen(false);
      setNewReq({
        licenseType: 'SUBSCRIPTION',
        subscriptionTier: 'STARTER',
        startDate: new Date().toISOString(),
      });
      navigate(`/admin/licenses/${created.id}`);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to create license');
    } finally {
      setCreating(false);
    }
  };

  const handleActivate = async (id: number) => {
    try {
      await licenseService.activate(id);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to activate');
    }
  };

  const handleSuspend = async (id: number) => {
    if (!window.confirm('Suspend this license?')) return;
    try {
      await licenseService.suspend(id);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to suspend');
    }
  };

  const handleCancel = async (id: number) => {
    if (!window.confirm('Cancel this license? This cannot be undone.')) return;
    try {
      await licenseService.cancel(id);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to cancel');
    }
  };

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'EXPIRED': return 'error';
      case 'SUSPENDED': return 'warning';
      case 'CANCELLED': return 'default';
      default: return 'default';
    }
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">License Management</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={() => setCreateOpen(true)}>
          New License
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {licenses.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <Verified sx={{ fontSize: 64, color: 'text.disabled', mb: 2 }} />
          <Typography color="text.secondary">No licenses yet. Create one to get started.</Typography>
        </Box>
      ) : (
        <TableContainer component={Paper}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>License Key</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Tier</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Start Date</TableCell>
                <TableCell>End Date</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {licenses.map(lic => (
                <TableRow key={lic.id} hover>
                  <TableCell>
                    <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>{lic.licenseKey}</Typography>
                  </TableCell>
                  <TableCell>
                    <Chip label={lic.licenseType} size="small" variant="outlined" />
                  </TableCell>
                  <TableCell>
                    {lic.subscriptionTier && <Chip label={lic.subscriptionTier} size="small" color="primary" />}
                  </TableCell>
                  <TableCell>
                    <Chip label={lic.licenseStatus} size="small" color={getStatusColor(lic.licenseStatus)} />
                  </TableCell>
                  <TableCell>{new Date(lic.startDate).toLocaleDateString()}</TableCell>
                  <TableCell>{lic.endDate ? new Date(lic.endDate).toLocaleDateString() : 'N/A'}</TableCell>
                  <TableCell align="right">
                    <Tooltip title="View Details">
                      <IconButton size="small" onClick={() => navigate(`/admin/licenses/${lic.id}`)}>
                        <Visibility fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    {lic.licenseStatus !== 'ACTIVE' && (
                      <Tooltip title="Activate">
                        <IconButton size="small" color="success" onClick={() => handleActivate(lic.id)}>
                          <CheckCircle fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    )}
                    {lic.licenseStatus === 'ACTIVE' && (
                      <Tooltip title="Suspend">
                        <IconButton size="small" color="warning" onClick={() => handleSuspend(lic.id)}>
                          <Block fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    )}
                    <Tooltip title="Cancel">
                      <IconButton size="small" color="error" onClick={() => handleCancel(lic.id)}>
                        <Cancel fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Create License Dialog */}
      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Create License</DialogTitle>
        <DialogContent>
          <FormControl fullWidth sx={{ mt: 1 }}>
            <InputLabel>License Type</InputLabel>
            <Select value={newReq.licenseType} label="License Type"
              onChange={e => setNewReq({ ...newReq, licenseType: e.target.value })}>
              <MenuItem value="SUBSCRIPTION">Subscription</MenuItem>
              <MenuItem value="PER_USER">Per User</MenuItem>
              <MenuItem value="PER_ORGANIZATION">Per Organization</MenuItem>
              <MenuItem value="TRIAL">Trial</MenuItem>
            </Select>
          </FormControl>
          <FormControl fullWidth sx={{ mt: 2 }}>
            <InputLabel>Subscription Tier</InputLabel>
            <Select value={newReq.subscriptionTier} label="Subscription Tier"
              onChange={e => setNewReq({ ...newReq, subscriptionTier: e.target.value })}>
              <MenuItem value="STARTER">Starter</MenuItem>
              <MenuItem value="PROFESSIONAL">Professional</MenuItem>
              <MenuItem value="ENTERPRISE">Enterprise</MenuItem>
              <MenuItem value="CUSTOM">Custom</MenuItem>
            </Select>
          </FormControl>
          <TextField
            fullWidth label="Max Users" type="number" sx={{ mt: 2 }}
            value={newReq.maxUsers || ''}
            onChange={e => setNewReq({ ...newReq, maxUsers: Number(e.target.value) || undefined })}
          />
          <TextField
            fullWidth label="Max Storage (GB)" type="number" sx={{ mt: 2 }}
            value={newReq.maxStorageGb || ''}
            onChange={e => setNewReq({ ...newReq, maxStorageGb: Number(e.target.value) || undefined })}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate} disabled={creating}>
            {creating ? 'Creating...' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default LicenseListPage;
