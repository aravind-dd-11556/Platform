import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Chip, CircularProgress, Alert, Paper, Grid,
  Card, CardContent, Divider, List, ListItem, ListItemIcon, ListItemText,
} from '@mui/material';
import { CheckCircle, Upgrade, Warning, Verified } from '@mui/icons-material';
import { licenseService } from '../../services/licenseService';
import { LicenseResponse, FeatureCheckResponse } from '../../types';

const SubscriptionManagePage: React.FC = () => {
  const [license, setLicense] = useState<LicenseResponse | null>(null);
  const [features, setFeatures] = useState<FeatureCheckResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = async () => {
    try {
      setLoading(true);
      const [currentLicense, featuresData] = await Promise.all([
        licenseService.getCurrent(),
        licenseService.listFeatures().catch(() => []),
      ]);
      setLicense(currentLicense);
      setFeatures(featuresData);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load subscription');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'ACTIVE': return 'success';
      case 'EXPIRED': return 'error';
      case 'SUSPENDED': return 'warning';
      case 'CANCELLED': return 'default';
      default: return 'default';
    }
  };

  const getTierColor = (tier?: string) => {
    switch (tier) {
      case 'STARTER': return 'primary';
      case 'PROFESSIONAL': return 'secondary';
      case 'ENTERPRISE': return 'error';
      case 'CUSTOM': return 'info';
      default: return 'default';
    }
  };

  const getDaysUntilExpiry = () => {
    if (!license?.endDate) return null;
    const now = new Date();
    const end = new Date(license.endDate);
    const diff = Math.floor((end.getTime() - now.getTime()) / (1000 * 60 * 60 * 24));
    return diff;
  };

  const daysUntilExpiry = getDaysUntilExpiry();
  const isExpiringSoon = daysUntilExpiry !== null && daysUntilExpiry <= 30;

  if (loading) return <Box sx={{ p: 3, textAlign: 'center' }}><CircularProgress /></Box>;
  if (!license) return <Alert severity="error">No subscription found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Subscription Management</Typography>
        <Button variant="contained" color="primary" startIcon={<Upgrade />}>
          Upgrade Plan
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {isExpiringSoon && daysUntilExpiry !== null && (
        <Alert severity="warning" icon={<Warning />} sx={{ mb: 2 }}>
          Your subscription expires in {daysUntilExpiry} days. Please renew to continue using premium features.
        </Alert>
      )}

      <Grid container spacing={3}>
        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Current Plan</Typography>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
                <Box>
                  <Typography variant="caption" color="text.secondary">License Key</Typography>
                  <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>{license.licenseKey}</Typography>
                </Box>
                {license.subscriptionTier && (
                  <Box>
                    <Typography variant="caption" color="text.secondary">Subscription Tier</Typography>
                    <Box sx={{ mt: 0.5 }}>
                      <Chip
                        label={license.subscriptionTier}
                        color={getTierColor(license.subscriptionTier)}
                        icon={<Verified />}
                        sx={{ fontWeight: 'bold' }}
                      />
                    </Box>
                  </Box>
                )}
                <Box>
                  <Typography variant="caption" color="text.secondary">Status</Typography>
                  <Box sx={{ mt: 0.5 }}>
                    <Chip label={license.licenseStatus} color={getStatusColor(license.licenseStatus)} />
                  </Box>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">License Type</Typography>
                  <Typography variant="body2">{license.licenseType}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Valid From</Typography>
                  <Typography variant="body2">{new Date(license.startDate).toLocaleDateString()}</Typography>
                </Box>
                {license.endDate && (
                  <Box>
                    <Typography variant="caption" color="text.secondary">Valid Until</Typography>
                    <Typography variant="body2">{new Date(license.endDate).toLocaleDateString()}</Typography>
                    {daysUntilExpiry !== null && daysUntilExpiry > 0 && (
                      <Typography variant="caption" color={isExpiringSoon ? 'warning.main' : 'text.secondary'}>
                        ({daysUntilExpiry} days remaining)
                      </Typography>
                    )}
                  </Box>
                )}
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Plan Limits</Typography>
              <Divider sx={{ mb: 2 }} />
              <List dense>
                <ListItem>
                  <ListItemIcon><CheckCircle color={license.maxUsers ? 'primary' : 'action'} /></ListItemIcon>
                  <ListItemText
                    primary="Users"
                    secondary={license.maxUsers ? `Up to ${license.maxUsers} users` : 'Unlimited users'}
                  />
                </ListItem>
                <ListItem>
                  <ListItemIcon><CheckCircle color={license.maxStorageGb ? 'primary' : 'action'} /></ListItemIcon>
                  <ListItemText
                    primary="Storage"
                    secondary={license.maxStorageGb ? `${license.maxStorageGb} GB` : 'Unlimited storage'}
                  />
                </ListItem>
                <ListItem>
                  <ListItemIcon><CheckCircle color={license.maxApiCallsPerMonth ? 'primary' : 'action'} /></ListItemIcon>
                  <ListItemText
                    primary="API Calls"
                    secondary={license.maxApiCallsPerMonth ? `${license.maxApiCallsPerMonth.toLocaleString()} per month` : 'Unlimited API calls'}
                  />
                </ListItem>
              </List>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Available Features</Typography>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
                {features.filter(f => f.isEnabled).map(feat => (
                  <Chip
                    key={feat.featureCode}
                    label={feat.featureCode}
                    color="success"
                    icon={<CheckCircle />}
                  />
                ))}
                {features.filter(f => f.isEnabled).length === 0 && (
                  <Typography color="text.secondary">No premium features available</Typography>
                )}
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Upgrade Options</Typography>
              <Divider sx={{ mb: 2 }} />
              <Grid container spacing={2}>
                <Grid item xs={12} sm={6} md={4}>
                  <Paper variant="outlined" sx={{ p: 2 }}>
                    <Typography variant="h6" gutterBottom>Professional</Typography>
                    <Typography variant="h4" color="primary" gutterBottom>$99/mo</Typography>
                    <List dense>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="100 users" />
                      </ListItem>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="500 GB storage" />
                      </ListItem>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="Custom branding" />
                      </ListItem>
                    </List>
                    <Button fullWidth variant="outlined" sx={{ mt: 2 }}>
                      Select Plan
                    </Button>
                  </Paper>
                </Grid>

                <Grid item xs={12} sm={6} md={4}>
                  <Paper variant="outlined" sx={{ p: 2, borderColor: 'primary.main', borderWidth: 2 }}>
                    <Chip label="Popular" color="primary" size="small" sx={{ mb: 1 }} />
                    <Typography variant="h6" gutterBottom>Enterprise</Typography>
                    <Typography variant="h4" color="primary" gutterBottom>$499/mo</Typography>
                    <List dense>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="Unlimited users" />
                      </ListItem>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="5 TB storage" />
                      </ListItem>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="All features" />
                      </ListItem>
                    </List>
                    <Button fullWidth variant="contained" sx={{ mt: 2 }}>
                      Select Plan
                    </Button>
                  </Paper>
                </Grid>

                <Grid item xs={12} sm={6} md={4}>
                  <Paper variant="outlined" sx={{ p: 2 }}>
                    <Typography variant="h6" gutterBottom>Custom</Typography>
                    <Typography variant="h4" color="primary" gutterBottom>Contact Us</Typography>
                    <List dense>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="Tailored limits" />
                      </ListItem>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="Dedicated support" />
                      </ListItem>
                      <ListItem>
                        <ListItemIcon><CheckCircle fontSize="small" /></ListItemIcon>
                        <ListItemText primary="SLA guarantee" />
                      </ListItem>
                    </List>
                    <Button fullWidth variant="outlined" sx={{ mt: 2 }}>
                      Contact Sales
                    </Button>
                  </Paper>
                </Grid>
              </Grid>
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </Box>
  );
};

export default SubscriptionManagePage;
