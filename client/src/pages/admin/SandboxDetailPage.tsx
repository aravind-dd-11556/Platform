import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Chip, CircularProgress, Alert, Grid,
  Card, CardContent, Divider, Dialog, DialogTitle, DialogContent, DialogActions,
  TextField, Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
} from '@mui/material';
import {
  ArrowBack, SwapHoriz, Refresh, ContentCopy, Settings,
} from '@mui/icons-material';
import { useNavigate, useParams } from 'react-router-dom';
import { sandboxService } from '../../services/sandboxService';
import { SandboxResponse, SandboxPromotionResponse } from '../../types';

const SandboxDetailPage: React.FC = () => {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [sandbox, setSandbox] = useState<SandboxResponse | null>(null);
  const [promotions, setPromotions] = useState<SandboxPromotionResponse[]>([]);
  const [config, setConfig] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [configDialogOpen, setConfigDialogOpen] = useState(false);
  const [configKey, setConfigKey] = useState('');
  const [configValue, setConfigValue] = useState('');

  const loadData = async () => {
    if (!id) return;
    try {
      setLoading(true);
      const [sandboxData, promotionData, configData] = await Promise.all([
        sandboxService.get(Number(id)),
        sandboxService.getPromotionHistory(Number(id)).catch(() => []),
        sandboxService.getConfig(Number(id)).catch(() => ({})),
      ]);
      setSandbox(sandboxData);
      setPromotions(promotionData);
      setConfig(configData);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load sandbox');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, [id]);

  const handleSwitch = async () => {
    if (!id) return;
    try {
      await sandboxService.switchToSandbox(Number(id));
      setError(null);
      alert('Switched to sandbox context. All operations will now use sandbox data.');
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to switch context');
    }
  };

  const handleReset = async () => {
    if (!id || !window.confirm('Reset this sandbox? All data will be cleared.')) return;
    try {
      await sandboxService.reset(Number(id));
      setError(null);
      alert('Sandbox reset successfully');
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to reset');
    }
  };

  const handleSetConfig = async () => {
    if (!id || !configKey.trim()) return;
    try {
      await sandboxService.setConfig(Number(id), configKey, { configKey, configValue });
      setConfigDialogOpen(false);
      setConfigKey('');
      setConfigValue('');
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to set config');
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

  const getPromotionStatusColor = (status: string) => {
    switch (status) {
      case 'COMPLETED': return 'success';
      case 'IN_PROGRESS': return 'info';
      case 'FAILED': return 'error';
      case 'ROLLED_BACK': return 'warning';
      default: return 'default';
    }
  };

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!sandbox) return <Alert severity="error">Sandbox not found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
        <Button startIcon={<ArrowBack />} onClick={() => navigate('/admin/sandboxes')} sx={{ mr: 2 }}>
          Back
        </Button>
        <Typography variant="h5" sx={{ flexGrow: 1 }}>Sandbox Details</Typography>
        <Box>
          <Button variant="contained" color="primary" startIcon={<SwapHoriz />}
            onClick={handleSwitch} sx={{ mr: 1 }}>
            Switch to Sandbox
          </Button>
          <Button variant="outlined" color="warning" startIcon={<Refresh />}
            onClick={handleReset} sx={{ mr: 1 }}>
            Reset
          </Button>
          <Button variant="outlined" startIcon={<ContentCopy />}
            onClick={() => navigate(`/admin/sandboxes/${id}/promote`)}>
            Promote
          </Button>
        </Box>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Grid container spacing={3}>
        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Sandbox Information</Typography>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1.5 }}>
                <Box>
                  <Typography variant="caption" color="text.secondary">Sandbox Name</Typography>
                  <Typography variant="body2">{sandbox.sandboxName}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Type</Typography>
                  <Box><Chip label={sandbox.sandboxType} size="small" color={getTypeColor(sandbox.sandboxType)} /></Box>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Slug</Typography>
                  <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>{sandbox.sandboxSlug}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Status</Typography>
                  <Box><Chip label={sandbox.isActive ? 'Active' : 'Inactive'} size="small" color={sandbox.isActive ? 'success' : 'default'} /></Box>
                </Box>
                {sandbox.sourceTenantId && (
                  <Box>
                    <Typography variant="caption" color="text.secondary">Source Tenant ID</Typography>
                    <Typography variant="body2">{sandbox.sourceTenantId}</Typography>
                  </Box>
                )}
                <Box>
                  <Typography variant="caption" color="text.secondary">Auto-Reset</Typography>
                  <Typography variant="body2">{sandbox.autoResetEnabled ? `Yes (every ${sandbox.resetIntervalDays} days)` : 'No'}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Last Reset</Typography>
                  <Typography variant="body2">{sandbox.lastResetAt ? new Date(sandbox.lastResetAt).toLocaleString() : 'Never'}</Typography>
                </Box>
                {sandbox.expiresAt && (
                  <Box>
                    <Typography variant="caption" color="text.secondary">Expires At</Typography>
                    <Typography variant="body2">{new Date(sandbox.expiresAt).toLocaleString()}</Typography>
                  </Box>
                )}
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
                <Typography variant="h6">Configuration</Typography>
                <Button size="small" startIcon={<Settings />} onClick={() => setConfigDialogOpen(true)}>
                  Set Config
                </Button>
              </Box>
              <Divider sx={{ mb: 2 }} />
              {Object.keys(config).length === 0 ? (
                <Typography color="text.secondary">No configuration set.</Typography>
              ) : (
                <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1 }}>
                  {Object.entries(config).map(([key, value]) => (
                    <Box key={key}>
                      <Typography variant="caption" color="text.secondary">{key}</Typography>
                      <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>{value}</Typography>
                    </Box>
                  ))}
                </Box>
              )}
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Promotion History</Typography>
              <Divider sx={{ mb: 2 }} />
              {promotions.length === 0 ? (
                <Typography color="text.secondary">No promotions yet.</Typography>
              ) : (
                <TableContainer>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell>Date</TableCell>
                        <TableCell>Target Tenant</TableCell>
                        <TableCell>Type</TableCell>
                        <TableCell>Status</TableCell>
                        <TableCell align="right">Records Promoted</TableCell>
                        <TableCell>Error</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {promotions.map(promo => (
                        <TableRow key={promo.id}>
                          <TableCell>{promo.startedAt ? new Date(promo.startedAt).toLocaleString() : 'N/A'}</TableCell>
                          <TableCell>{promo.targetTenantId}</TableCell>
                          <TableCell><Chip label={promo.promotionType} size="small" /></TableCell>
                          <TableCell>
                            <Chip label={promo.promotionStatus} size="small" color={getPromotionStatusColor(promo.promotionStatus)} />
                          </TableCell>
                          <TableCell align="right">{promo.recordsPromoted || 0}</TableCell>
                          <TableCell>{promo.errorMessage || '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
              )}
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      {/* Set Config Dialog */}
      <Dialog open={configDialogOpen} onClose={() => setConfigDialogOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Set Configuration</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus fullWidth label="Config Key" value={configKey}
            onChange={e => setConfigKey(e.target.value)}
            sx={{ mt: 1 }}
          />
          <TextField
            fullWidth label="Config Value" value={configValue}
            onChange={e => setConfigValue(e.target.value)}
            sx={{ mt: 2 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfigDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSetConfig} disabled={!configKey.trim()}>
            Set
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default SandboxDetailPage;
