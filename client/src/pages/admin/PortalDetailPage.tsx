import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Chip, CircularProgress, Alert, Grid,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  Card, CardContent, Divider, Dialog, DialogTitle, DialogContent, DialogActions,
  TextField, FormControl, InputLabel, Select, MenuItem, IconButton, Tooltip,
} from '@mui/material';
import { ArrowBack, PersonAdd, Delete, Add } from '@mui/icons-material';
import { useNavigate, useParams } from 'react-router-dom';
import { portalService } from '../../services/portalService';
import { PortalResponse, PortalUserResponse, PortalFeatureResponse } from '../../types';

const PortalDetailPage: React.FC = () => {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [portal, setPortal] = useState<PortalResponse | null>(null);
  const [users, setUsers] = useState<PortalUserResponse[]>([]);
  const [features, setFeatures] = useState<PortalFeatureResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [userDialogOpen, setUserDialogOpen] = useState(false);
  const [featureDialogOpen, setFeatureDialogOpen] = useState(false);
  const [newUserId, setNewUserId] = useState<number>(0);
  const [newAccessLevel, setNewAccessLevel] = useState('VIEWER');
  const [newFeatureCode, setNewFeatureCode] = useState('');

  const loadData = async () => {
    if (!id) return;
    try {
      setLoading(true);
      const [portalData, usersData, featuresData] = await Promise.all([
        portalService.get(Number(id)),
        portalService.listUsers(Number(id)).catch(() => []),
        portalService.listFeatures(Number(id)).catch(() => []),
      ]);
      setPortal(portalData);
      setUsers(usersData);
      setFeatures(featuresData);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load portal');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, [id]);

  const handleGrantAccess = async () => {
    if (!id || !newUserId) return;
    try {
      await portalService.grantAccess(Number(id), {
        userId: newUserId,
        accessLevel: newAccessLevel,
      });
      setUserDialogOpen(false);
      setNewUserId(0);
      setNewAccessLevel('VIEWER');
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to grant access');
    }
  };

  const handleRevokeAccess = async (userId: number) => {
    if (!id || !window.confirm('Revoke access for this user?')) return;
    try {
      await portalService.revokeAccess(Number(id), userId);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to revoke access');
    }
  };

  const handleEnableFeature = async () => {
    if (!id || !newFeatureCode.trim()) return;
    try {
      await portalService.enableFeature(Number(id), { featureCode: newFeatureCode });
      setFeatureDialogOpen(false);
      setNewFeatureCode('');
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to enable feature');
    }
  };

  const handleDisableFeature = async (featureCode: string) => {
    if (!id || !window.confirm('Disable this feature?')) return;
    try {
      await portalService.disableFeature(Number(id), featureCode);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to disable feature');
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
  if (!portal) return <Alert severity="error">Portal not found</Alert>;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
        <Button startIcon={<ArrowBack />} onClick={() => navigate('/admin/portals')} sx={{ mr: 2 }}>
          Back
        </Button>
        <Typography variant="h5" sx={{ flexGrow: 1 }}>Portal Details</Typography>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Grid container spacing={3}>
        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>Portal Information</Typography>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1.5 }}>
                <Box>
                  <Typography variant="caption" color="text.secondary">Portal Name</Typography>
                  <Typography variant="body2">{portal.portalName}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Type</Typography>
                  <Box><Chip label={portal.portalType} size="small" color={getTypeColor(portal.portalType)} /></Box>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">Slug</Typography>
                  <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>{portal.portalSlug}</Typography>
                </Box>
                {portal.customDomain && (
                  <Box>
                    <Typography variant="caption" color="text.secondary">Custom Domain</Typography>
                    <Typography variant="body2">{portal.customDomain}</Typography>
                  </Box>
                )}
                <Box>
                  <Typography variant="caption" color="text.secondary">Status</Typography>
                  <Box><Chip label={portal.isActive ? 'Active' : 'Inactive'} size="small" color={portal.isActive ? 'success' : 'default'} /></Box>
                </Box>
              </Box>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
                <Typography variant="h6">Portal Users</Typography>
                <Button size="small" startIcon={<PersonAdd />} onClick={() => setUserDialogOpen(true)}>
                  Grant Access
                </Button>
              </Box>
              <Divider sx={{ mb: 2 }} />
              {users.length === 0 ? (
                <Typography color="text.secondary">No users yet.</Typography>
              ) : (
                <TableContainer>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell>User ID</TableCell>
                        <TableCell>Username</TableCell>
                        <TableCell>Access Level</TableCell>
                        <TableCell>Granted At</TableCell>
                        <TableCell>Last Accessed</TableCell>
                        <TableCell align="right">Actions</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {users.map(user => (
                        <TableRow key={user.id}>
                          <TableCell>{user.userId}</TableCell>
                          <TableCell>{user.username || 'N/A'}</TableCell>
                          <TableCell><Chip label={user.accessLevel} size="small" /></TableCell>
                          <TableCell>{new Date(user.grantedAt).toLocaleDateString()}</TableCell>
                          <TableCell>{user.lastAccessedAt ? new Date(user.lastAccessedAt).toLocaleDateString() : 'Never'}</TableCell>
                          <TableCell align="right">
                            <Tooltip title="Revoke Access">
                              <IconButton size="small" color="error" onClick={() => handleRevokeAccess(user.userId)}>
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
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
                <Typography variant="h6">Portal Features</Typography>
                <Button size="small" startIcon={<Add />} onClick={() => setFeatureDialogOpen(true)}>
                  Enable Feature
                </Button>
              </Box>
              <Divider sx={{ mb: 2 }} />
              <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
                {features.map(feat => (
                  <Chip
                    key={feat.id}
                    label={feat.featureCode}
                    color={feat.isEnabled ? 'success' : 'default'}
                    onDelete={() => handleDisableFeature(feat.featureCode)}
                  />
                ))}
                {features.length === 0 && <Typography color="text.secondary">No features enabled yet.</Typography>}
              </Box>
            </CardContent>
          </Card>
        </Grid>
      </Grid>

      {/* Grant Access Dialog */}
      <Dialog open={userDialogOpen} onClose={() => setUserDialogOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Grant Portal Access</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus fullWidth type="number" label="User ID" value={newUserId || ''}
            onChange={e => setNewUserId(Number(e.target.value))}
            sx={{ mt: 1 }}
          />
          <FormControl fullWidth sx={{ mt: 2 }}>
            <InputLabel>Access Level</InputLabel>
            <Select value={newAccessLevel} label="Access Level"
              onChange={e => setNewAccessLevel(e.target.value)}>
              <MenuItem value="VIEWER">Viewer</MenuItem>
              <MenuItem value="CONTRIBUTOR">Contributor</MenuItem>
              <MenuItem value="ADMIN">Admin</MenuItem>
            </Select>
          </FormControl>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setUserDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleGrantAccess} disabled={!newUserId}>
            Grant Access
          </Button>
        </DialogActions>
      </Dialog>

      {/* Enable Feature Dialog */}
      <Dialog open={featureDialogOpen} onClose={() => setFeatureDialogOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Enable Feature</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus fullWidth label="Feature Code" value={newFeatureCode}
            onChange={e => setNewFeatureCode(e.target.value)}
            helperText="e.g., CUSTOM_BRANDING, ADVANCED_REPORTS"
            sx={{ mt: 1 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setFeatureDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleEnableFeature} disabled={!newFeatureCode.trim()}>
            Enable
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default PortalDetailPage;
