import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, IconButton, Chip, CircularProgress, Alert,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Paper,
  Tabs, Tab, Dialog, DialogTitle, DialogContent, DialogActions,
  FormControl, InputLabel, Select, MenuItem, TextField, Switch, FormControlLabel,
  Tooltip,
} from '@mui/material';
import {
  Add as AddIcon,
  Edit as EditIcon,
  Delete as DeleteIcon,
  Refresh as RefreshIcon,
  Cloud as CloudIcon,
  Storage as StorageIcon,
  Dns as DnsIcon,
  Email as EmailIcon,
  Memory as MemoryIcon,
  Star as StarIcon,
} from '@mui/icons-material';
import { infrastructureService } from '../../services/infrastructureService';
import { InfrastructureConfigRequest, InfrastructureConfigResponse } from '../../types';

const LAYERS = ['STORAGE', 'DATABASE', 'MESSAGING', 'CACHING'] as const;
const PROVIDERS = ['AWS', 'GCP', 'AZURE', 'ON_PREMISE'] as const;

const LAYER_LABELS: Record<string, string> = {
  STORAGE: 'Storage',
  DATABASE: 'Database',
  MESSAGING: 'Messaging',
  CACHING: 'Caching',
};

const LAYER_ICONS: Record<string, React.ReactElement> = {
  STORAGE: <StorageIcon fontSize="small" />,
  DATABASE: <DnsIcon fontSize="small" />,
  MESSAGING: <EmailIcon fontSize="small" />,
  CACHING: <MemoryIcon fontSize="small" />,
};

const PROVIDER_LABELS: Record<string, string> = {
  AWS: 'Amazon Web Services',
  GCP: 'Google Cloud Platform',
  AZURE: 'Microsoft Azure',
  ON_PREMISE: 'On-Premise',
};

const PROVIDER_SHORT: Record<string, string> = {
  AWS: 'AWS',
  GCP: 'GCP',
  AZURE: 'Azure',
  ON_PREMISE: 'On-Premise',
};

// Suggested config keys per provider+layer
const CONFIG_HINTS: Record<string, Record<string, string[]>> = {
  STORAGE: {
    AWS: ['region', 'bucket', 'accessKeyId', 'secretAccessKey'],
    GCP: ['region', 'bucket', 'serviceAccountJson'],
    AZURE: ['region', 'storageAccount', 'container', 'accessKey'],
    ON_PREMISE: ['basePath'],
  },
  DATABASE: {
    AWS: ['region', 'instanceEndpoint', 'database', 'username', 'password'],
    GCP: ['region', 'instanceConnectionName', 'database', 'username', 'password'],
    AZURE: ['region', 'serverName', 'database', 'username', 'password'],
    ON_PREMISE: ['host', 'port', 'database', 'username', 'password'],
  },
  MESSAGING: {
    AWS: ['region', 'queueUrl', 'accessKeyId', 'secretAccessKey'],
    GCP: ['projectId', 'topicName', 'serviceAccountJson'],
    AZURE: ['connectionString', 'eventHubName'],
    ON_PREMISE: ['bootstrapServers', 'groupId'],
  },
  CACHING: {
    AWS: ['region', 'endpoint', 'port'],
    GCP: ['region', 'host', 'port'],
    AZURE: ['connectionString'],
    ON_PREMISE: ['host', 'port', 'type'],
  },
};

const InfrastructureListPage: React.FC = () => {
  const [configs, setConfigs] = useState<InfrastructureConfigResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState(0);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<InfrastructureConfigResponse | null>(null);
  const [saving, setSaving] = useState(false);

  // Form state
  const [formProvider, setFormProvider] = useState<string>('ON_PREMISE');
  const [formConfig, setFormConfig] = useState<Array<{ key: string; value: string }>>([]);
  const [formActive, setFormActive] = useState(true);
  const [formDefault, setFormDefault] = useState(false);

  const currentLayer = LAYERS[activeTab];

  const loadConfigs = async () => {
    try {
      setLoading(true);
      const data = await infrastructureService.list();
      setConfigs(data);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load infrastructure configs');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadConfigs(); }, []);

  const filteredConfigs = configs.filter(c => c.infrastructureLayer === currentLayer);

  const openCreateDialog = () => {
    setEditing(null);
    setFormProvider('ON_PREMISE');
    const hints = CONFIG_HINTS[currentLayer]?.ON_PREMISE || [];
    setFormConfig(hints.map(k => ({ key: k, value: '' })));
    setFormActive(true);
    setFormDefault(false);
    setDialogOpen(true);
  };

  const openEditDialog = (config: InfrastructureConfigResponse) => {
    setEditing(config);
    setFormProvider(config.providerType);
    const entries = Object.entries(config.providerConfig || {});
    setFormConfig(entries.map(([key, value]) => ({ key, value: String(value) })));
    setFormActive(config.isActive);
    setFormDefault(config.isDefault);
    setDialogOpen(true);
  };

  const handleProviderChange = (provider: string) => {
    setFormProvider(provider);
    if (!editing) {
      const hints = CONFIG_HINTS[currentLayer]?.[provider] || [];
      setFormConfig(hints.map(k => ({ key: k, value: '' })));
    }
  };

  const handleConfigKeyChange = (index: number, key: string) => {
    setFormConfig(prev => prev.map((item, i) => i === index ? { ...item, key } : item));
  };

  const handleConfigValueChange = (index: number, value: string) => {
    setFormConfig(prev => prev.map((item, i) => i === index ? { ...item, value } : item));
  };

  const addConfigRow = () => {
    setFormConfig(prev => [...prev, { key: '', value: '' }]);
  };

  const removeConfigRow = (index: number) => {
    setFormConfig(prev => prev.filter((_, i) => i !== index));
  };

  const handleSave = async () => {
    try {
      setSaving(true);
      const providerConfig: Record<string, any> = {};
      formConfig.forEach(({ key, value }) => {
        if (key.trim()) {
          providerConfig[key.trim()] = value;
        }
      });

      const req: InfrastructureConfigRequest = {
        infrastructureLayer: currentLayer,
        providerType: formProvider,
        providerConfig,
        isActive: formActive,
        isDefault: formDefault,
      };

      if (editing) {
        await infrastructureService.update(editing.id, req);
        setSuccess('Configuration updated successfully');
      } else {
        await infrastructureService.create(req);
        setSuccess('Configuration created successfully');
      }

      setDialogOpen(false);
      await loadConfigs();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to save configuration');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (config: InfrastructureConfigResponse) => {
    if (!window.confirm(`Delete ${PROVIDER_SHORT[config.providerType]} ${LAYER_LABELS[config.infrastructureLayer]} configuration?`)) return;
    try {
      await infrastructureService.remove(config.id);
      setSuccess('Configuration deleted');
      await loadConfigs();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to delete configuration');
    }
  };

  const formatDate = (dateStr: string) => {
    if (!dateStr) return '-';
    return new Date(dateStr).toLocaleDateString();
  };

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  return (
    <Box sx={{ p: 3 }}>
      {/* Header */}
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Infrastructure Configuration</Typography>
        <Box sx={{ display: 'flex', gap: 1 }}>
          <Button startIcon={<RefreshIcon />} onClick={loadConfigs} size="small">
            Refresh
          </Button>
          <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
            Add Configuration
          </Button>
        </Box>
      </Box>

      {/* Alerts */}
      {error && (
        <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>
          {error}
        </Alert>
      )}
      {success && (
        <Alert severity="success" sx={{ mb: 2 }} onClose={() => setSuccess(null)}>
          {success}
        </Alert>
      )}

      {/* Tabs */}
      <Tabs
        value={activeTab}
        onChange={(_, v) => setActiveTab(v)}
        sx={{ mb: 2, borderBottom: 1, borderColor: 'divider' }}
      >
        {LAYERS.map((layer) => (
          <Tab
            key={layer}
            label={LAYER_LABELS[layer]}
            icon={LAYER_ICONS[layer]}
            iconPosition="start"
            sx={{ minHeight: 48 }}
          />
        ))}
      </Tabs>

      {/* Table */}
      {filteredConfigs.length === 0 ? (
        <Box sx={{ textAlign: 'center', py: 8 }}>
          <CloudIcon sx={{ fontSize: 64, color: 'text.disabled', mb: 2 }} />
          <Typography color="text.secondary">
            No {LAYER_LABELS[currentLayer].toLowerCase()} configurations yet.
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
            Click "Add Configuration" to set up a {LAYER_LABELS[currentLayer].toLowerCase()} provider.
          </Typography>
        </Box>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Provider</TableCell>
                <TableCell>Configuration</TableCell>
                <TableCell align="center">Status</TableCell>
                <TableCell align="center">Default</TableCell>
                <TableCell>Created</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {filteredConfigs.map(config => (
                <TableRow key={config.id} hover>
                  <TableCell>
                    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                      <CloudIcon fontSize="small" color="action" />
                      <Box>
                        <Typography variant="body2" fontWeight={500}>
                          {PROVIDER_LABELS[config.providerType] || config.providerType}
                        </Typography>
                        <Typography variant="caption" color="text.secondary">
                          {PROVIDER_SHORT[config.providerType]}
                        </Typography>
                      </Box>
                    </Box>
                  </TableCell>
                  <TableCell>
                    <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                      {Object.entries(config.providerConfig || {}).slice(0, 3).map(([key, value]) => (
                        <Chip
                          key={key}
                          label={`${key}: ${String(value).substring(0, 20)}${String(value).length > 20 ? '...' : ''}`}
                          size="small"
                          variant="outlined"
                        />
                      ))}
                      {Object.keys(config.providerConfig || {}).length > 3 && (
                        <Chip label={`+${Object.keys(config.providerConfig).length - 3} more`} size="small" />
                      )}
                    </Box>
                  </TableCell>
                  <TableCell align="center">
                    <Chip
                      label={config.isActive ? 'Active' : 'Inactive'}
                      size="small"
                      color={config.isActive ? 'success' : 'default'}
                    />
                  </TableCell>
                  <TableCell align="center">
                    {config.isDefault && (
                      <Tooltip title="Default provider for this layer">
                        <StarIcon fontSize="small" color="primary" />
                      </Tooltip>
                    )}
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2" color="text.secondary">
                      {formatDate(config.createdAt)}
                    </Typography>
                  </TableCell>
                  <TableCell align="right">
                    <Tooltip title="Edit">
                      <IconButton size="small" onClick={() => openEditDialog(config)}>
                        <EditIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title="Delete">
                      <IconButton size="small" color="error" onClick={() => handleDelete(config)}>
                        <DeleteIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Summary */}
      <Box sx={{ mt: 2, display: 'flex', gap: 3 }}>
        {LAYERS.map(layer => {
          const count = configs.filter(c => c.infrastructureLayer === layer).length;
          return (
            <Typography key={layer} variant="body2" color="text.secondary">
              {LAYER_LABELS[layer]}: {count} config{count !== 1 ? 's' : ''}
            </Typography>
          );
        })}
      </Box>

      {/* Create/Edit Dialog */}
      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>
          {editing ? 'Edit' : 'Add'} {LAYER_LABELS[currentLayer]} Configuration
        </DialogTitle>
        <DialogContent>
          <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2, mt: 1 }}>
            {/* Provider Select */}
            <FormControl fullWidth size="small">
              <InputLabel>Provider</InputLabel>
              <Select
                value={formProvider}
                label="Provider"
                onChange={e => handleProviderChange(e.target.value)}
                disabled={!!editing}
              >
                {PROVIDERS.map(p => (
                  <MenuItem key={p} value={p}>{PROVIDER_LABELS[p]}</MenuItem>
                ))}
              </Select>
            </FormControl>

            {/* Config Key-Value Pairs */}
            <Typography variant="subtitle2" sx={{ mt: 1 }}>Provider Configuration</Typography>
            {formConfig.map((item, index) => (
              <Box key={index} sx={{ display: 'flex', gap: 1, alignItems: 'center' }}>
                <TextField
                  size="small"
                  label="Key"
                  value={item.key}
                  onChange={e => handleConfigKeyChange(index, e.target.value)}
                  sx={{ flex: 1 }}
                />
                <TextField
                  size="small"
                  label="Value"
                  value={item.value}
                  onChange={e => handleConfigValueChange(index, e.target.value)}
                  sx={{ flex: 2 }}
                  type={item.key.toLowerCase().includes('secret') || item.key.toLowerCase().includes('password') || item.key.toLowerCase().includes('key') ? 'password' : 'text'}
                />
                <IconButton size="small" onClick={() => removeConfigRow(index)} color="error">
                  <DeleteIcon fontSize="small" />
                </IconButton>
              </Box>
            ))}
            <Button size="small" startIcon={<AddIcon />} onClick={addConfigRow} sx={{ alignSelf: 'flex-start' }}>
              Add Field
            </Button>

            {/* Toggles */}
            <Box sx={{ display: 'flex', gap: 3, mt: 1 }}>
              <FormControlLabel
                control={<Switch checked={formActive} onChange={e => setFormActive(e.target.checked)} />}
                label="Active"
              />
              <FormControlLabel
                control={<Switch checked={formDefault} onChange={e => setFormDefault(e.target.checked)} />}
                label="Default Provider"
              />
            </Box>
          </Box>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSave} disabled={saving}>
            {saving ? 'Saving...' : editing ? 'Update' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default InfrastructureListPage;
