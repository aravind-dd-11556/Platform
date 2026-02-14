import React, { useEffect, useState } from 'react';
import {
  Box, Typography, CircularProgress, Alert, Grid,
  Card, CardContent, Divider, FormControl, InputLabel, Select, MenuItem,
} from '@mui/material';
import { BarChart, ShowChart, Storage, Api } from '@mui/icons-material';
import { licenseService } from '../../services/licenseService';
import { LicenseResponse, LicenseUsageResponse } from '../../types';

const LicenseUsagePage: React.FC = () => {
  const [license, setLicense] = useState<LicenseResponse | null>(null);
  const [usage, setUsage] = useState<LicenseUsageResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [period, setPeriod] = useState<string>('30');

  const loadData = async () => {
    try {
      setLoading(true);
      const currentLicense = await licenseService.getCurrent();
      setLicense(currentLicense);

      const endDate = new Date();
      const startDate = new Date();
      startDate.setDate(startDate.getDate() - Number(period));

      const usageData = await licenseService.getUsage(
        currentLicense.id,
        startDate.toISOString().split('T')[0],
        endDate.toISOString().split('T')[0]
      );
      setUsage(usageData);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load usage data');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, [period]);

  const calculateTotals = () => {
    if (usage.length === 0) return { apiCalls: 0, storage: 0, records: 0, users: 0 };
    const latest = usage[usage.length - 1];
    const totalApiCalls = usage.reduce((sum, u) => sum + u.apiCalls, 0);
    const totalRecords = usage.reduce((sum, u) => sum + u.recordsCreated + u.recordsUpdated, 0);
    return {
      apiCalls: totalApiCalls,
      storage: latest.storageUsedGb,
      records: totalRecords,
      users: latest.activeUsers,
    };
  };

  const getUsagePercent = (used: number, max?: number) => {
    if (!max) return 0;
    return Math.min(Math.round((used / max) * 100), 100);
  };

  const totals = calculateTotals();

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!license) return <Alert severity="error">No license found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">License Usage Dashboard</Typography>
        <FormControl sx={{ minWidth: 150 }}>
          <InputLabel>Time Period</InputLabel>
          <Select value={period} label="Time Period" size="small"
            onChange={e => setPeriod(e.target.value)}>
            <MenuItem value="7">Last 7 days</MenuItem>
            <MenuItem value="30">Last 30 days</MenuItem>
            <MenuItem value="90">Last 90 days</MenuItem>
          </Select>
        </FormControl>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Grid container spacing={3}>
        <Grid item xs={12} sm={6} md={3}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
                <BarChart sx={{ mr: 1, color: 'primary.main' }} />
                <Typography variant="h6">Active Users</Typography>
              </Box>
              <Typography variant="h3" color="primary">{totals.users}</Typography>
              {license.maxUsers && (
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    {totals.users} / {license.maxUsers} ({getUsagePercent(totals.users, license.maxUsers)}%)
                  </Typography>
                </Box>
              )}
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} sm={6} md={3}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
                <Storage sx={{ mr: 1, color: 'secondary.main' }} />
                <Typography variant="h6">Storage</Typography>
              </Box>
              <Typography variant="h3" color="secondary">{totals.storage.toFixed(2)} GB</Typography>
              {license.maxStorageGb && (
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    {totals.storage.toFixed(2)} / {license.maxStorageGb} GB ({getUsagePercent(totals.storage, license.maxStorageGb)}%)
                  </Typography>
                </Box>
              )}
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} sm={6} md={3}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
                <Api sx={{ mr: 1, color: 'info.main' }} />
                <Typography variant="h6">API Calls</Typography>
              </Box>
              <Typography variant="h3" color="info.main">{totals.apiCalls.toLocaleString()}</Typography>
              {license.maxApiCallsPerMonth && (
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    {totals.apiCalls.toLocaleString()} / {license.maxApiCallsPerMonth.toLocaleString()} ({getUsagePercent(totals.apiCalls, license.maxApiCallsPerMonth)}%)
                  </Typography>
                </Box>
              )}
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} sm={6} md={3}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
                <ShowChart sx={{ mr: 1, color: 'success.main' }} />
                <Typography variant="h6">Records</Typography>
              </Box>
              <Typography variant="h3" color="success.main">{totals.records.toLocaleString()}</Typography>
              <Typography variant="caption" color="text.secondary">Created + Updated</Typography>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Usage Trend</Typography>
              <Divider sx={{ mb: 2 }} />
              {usage.length === 0 ? (
                <Typography color="text.secondary">No usage data for selected period</Typography>
              ) : (
                <Box sx={{ overflowX: 'auto' }}>
                  <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                    <thead>
                      <tr style={{ borderBottom: '1px solid #ddd' }}>
                        <th style={{ textAlign: 'left', padding: '8px' }}>Date</th>
                        <th style={{ textAlign: 'right', padding: '8px' }}>Users</th>
                        <th style={{ textAlign: 'right', padding: '8px' }}>Storage (GB)</th>
                        <th style={{ textAlign: 'right', padding: '8px' }}>API Calls</th>
                        <th style={{ textAlign: 'right', padding: '8px' }}>Created</th>
                        <th style={{ textAlign: 'right', padding: '8px' }}>Updated</th>
                      </tr>
                    </thead>
                    <tbody>
                      {usage.map((u, idx) => (
                        <tr key={idx} style={{ borderBottom: '1px solid #eee' }}>
                          <td style={{ padding: '8px' }}>{new Date(u.usageDate).toLocaleDateString()}</td>
                          <td style={{ textAlign: 'right', padding: '8px' }}>{u.activeUsers}</td>
                          <td style={{ textAlign: 'right', padding: '8px' }}>{u.storageUsedGb.toFixed(2)}</td>
                          <td style={{ textAlign: 'right', padding: '8px' }}>{u.apiCalls.toLocaleString()}</td>
                          <td style={{ textAlign: 'right', padding: '8px' }}>{u.recordsCreated}</td>
                          <td style={{ textAlign: 'right', padding: '8px' }}>{u.recordsUpdated}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </Box>
              )}
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </Box>
  );
};

export default LicenseUsagePage;
