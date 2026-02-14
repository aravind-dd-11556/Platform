import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Chip, CircularProgress, Alert, Grid,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  Card, CardContent, Divider,
} from '@mui/material';
import { ArrowBack, CheckCircle, Block, Cancel } from '@mui/icons-material';
import { useNavigate, useParams } from 'react-router-dom';
import { licenseService } from '../../services/licenseService';
import { LicenseResponse, LicenseUsageResponse, FeatureCheckResponse } from '../../types';

const LicenseDetailPage: React.FC = () => {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [license, setLicense] = useState<LicenseResponse | null>(null);
  const [usage, setUsage] = useState<LicenseUsageResponse[]>([]);
  const [features, setFeatures] = useState<FeatureCheckResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = async () => {
    if (!id) return;
    try {
      setLoading(true);
      const [lic, usageData, featuresData] = await Promise.all([
        licenseService.get(Number(id)),
        licenseService.getUsage(Number(id)).catch(() => []),
        licenseService.listFeatures().catch(() => []),
      ]);
      setLicense(lic);
      setUsage(usageData);
      setFeatures(featuresData);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load license');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, [id]);

  const handleActivate = async () => {
    if (!id) return;
    try {
      await licenseService.activate(Number(id));
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to activate');
    }
  };

  const handleSuspend = async () => {
    if (!id || !window.confirm('Suspend this license?')) return;
    try {
      await licenseService.suspend(Number(id));
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to suspend');
    }
  };

  const handleCancel = async () => {
    if (!id || !window.confirm('Cancel this license? This cannot be undone.')) return;
    try {
      await licenseService.cancel(Number(id));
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
  if (!license) return <Alert severity="error">License not found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
        <Button startIcon={<ArrowBack />} onClick={() => navigate('/admin/licenses')} sx={{ mr: 2 }}>
          Back
        </Button>
        <Typography variant="h5" sx={{ flexGrow: 1 }}>License Details</Typography>
        <Box>
          {license.licenseStatus !== 'ACTIVE' && (
            <Button variant="contained" color="success" startIcon={<CheckCircle />}
              onClick={handleActivate} sx={{ mr: 1 }}>
              Activate
            </Button>
          )}
          {license.licenseStatus === 'ACTIVE' && (
            <Button variant="outlined" color="warning" startIcon={<Block />}
              onClick={handleSuspend} sx={{ mr: 1 }}>
              Suspend
            </Button>
          )}
          <Button variant="outlined" color="error" startIcon={<Cancel />} onClick={handleCancel}>
            Cancel
          </Button>
        </Box>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Grid container spacing={3}>
        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>License Information</Typography>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1.5 }}>
                <Box>
                  <Typography variant="caption" color="text.secondary">License Key</Typography>
                  <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>{license.licenseKey}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Type</Typography>
                  <Box><Chip label={license.licenseType} size="small" variant="outlined" /></Box>
                </Box>
                {license.subscriptionTier && (
                  <Box>
                    <Typography variant="caption" color="text.secondary">Tier</Typography>
                    <Box><Chip label={license.subscriptionTier} size="small" color="primary" /></Box>
                  </Box>
                )}
                <Box>
                  <Typography variant="caption" color="text.secondary">Status</Typography>
                  <Box><Chip label={license.licenseStatus} size="small" color={getStatusColor(license.licenseStatus)} /></Box>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Start Date</Typography>
                  <Typography variant="body2">{new Date(license.startDate).toLocaleDateString()}</Typography>
                </Box>
                {license.endDate && (
                  <Box>
                    <Typography variant="caption" color="text.secondary">End Date</Typography>
                    <Typography variant="body2">{new Date(license.endDate).toLocaleDateString()}</Typography>
                  </Box>
                )}
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Quota Limits</Typography>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1.5 }}>
                <Box>
                  <Typography variant="caption" color="text.secondary">Max Users</Typography>
                  <Typography variant="body2">{license.maxUsers || 'Unlimited'}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Max Storage</Typography>
                  <Typography variant="body2">{license.maxStorageGb ? `${license.maxStorageGb} GB` : 'Unlimited'}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Max API Calls / Month</Typography>
                  <Typography variant="body2">{license.maxApiCallsPerMonth?.toLocaleString() || 'Unlimited'}</Typography>
                </Box>
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Features</Typography>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
                {features.map(feat => (
                  <Chip
                    key={feat.featureCode}
                    label={feat.featureCode}
                    color={feat.isEnabled ? 'success' : 'default'}
                    variant={feat.isEnabled ? 'filled' : 'outlined'}
                  />
                ))}
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Usage History</Typography>
              <Divider sx={{ mb: 2 }} />
              {usage.length === 0 ? (
                <Typography color="text.secondary">No usage data yet.</Typography>
              ) : (
                <TableContainer>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell>Date</TableCell>
                        <TableCell align="right">Active Users</TableCell>
                        <TableCell align="right">Storage (GB)</TableCell>
                        <TableCell align="right">API Calls</TableCell>
                        <TableCell align="right">Records Created</TableCell>
                        <TableCell align="right">Records Updated</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {usage.slice(0, 10).map((u, idx) => (
                        <TableRow key={idx}>
                          <TableCell>{new Date(u.usageDate).toLocaleDateString()}</TableCell>
                          <TableCell align="right">{u.activeUsers}</TableCell>
                          <TableCell align="right">{u.storageUsedGb.toFixed(2)}</TableCell>
                          <TableCell align="right">{u.apiCalls.toLocaleString()}</TableCell>
                          <TableCell align="right">{u.recordsCreated}</TableCell>
                          <TableCell align="right">{u.recordsUpdated}</TableCell>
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
    </Box>
  );
};

export default LicenseDetailPage;
