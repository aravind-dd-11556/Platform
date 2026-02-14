import React, { useState, useEffect, useCallback } from 'react';
import {
  Box, Button, Chip, Dialog, DialogActions, DialogContent,
  DialogTitle, FormControlLabel, IconButton, MenuItem, Paper,
  Select, Stack, Switch, Table, TableBody, TableCell, TableContainer, TableHead,
  TableRow, TextField, Tooltip, Typography, Alert, Collapse
} from '@mui/material';
import {
  Add as AddIcon,
  Delete as DeleteIcon,
  Edit as EditIcon,
  PlayArrow as TestIcon,
  History as HistoryIcon,
  CheckCircle as SuccessIcon,
  Error as ErrorIcon,
  Refresh as RetryIcon,
  Pending as PendingIcon,
  KeyboardArrowDown as ExpandIcon,
  KeyboardArrowUp as CollapseIcon,
  WebhookOutlined as WebhookIcon,
} from '@mui/icons-material';
import { webhookService } from '@/services/webhookService';
import type { WebhookEndpointResponse, WebhookEndpointRequest, WebhookDeliveryResponse } from '@/types';

const WEBHOOK_EVENTS = [
  'record.created', 'record.updated', 'record.deleted',
  'user.created', 'user.login', 'user.logout',
  'workflow.triggered', 'approval.requested', 'approval.completed',
  'form.submitted', 'document.uploaded', 'document.signed',
  'webhook.test', '*',
];

const defaultForm: WebhookEndpointRequest = {
  name: '',
  url: '',
  events: ['record.created'],
  isActive: true,
  description: '',
};

function DeliveryStatusChip({ status }: { status: WebhookDeliveryResponse['deliveryStatus'] }) {
  const map = {
    SUCCESS: { color: 'success' as const, icon: <SuccessIcon fontSize="small" /> },
    FAILED: { color: 'error' as const, icon: <ErrorIcon fontSize="small" /> },
    RETRYING: { color: 'warning' as const, icon: <RetryIcon fontSize="small" /> },
    PENDING: { color: 'default' as const, icon: <PendingIcon fontSize="small" /> },
  };
  const { color, icon } = map[status] ?? map.PENDING;
  return <Chip label={status} color={color} icon={icon} size="small" />;
}

function DeliveryHistoryPanel({ webhookId }: { webhookId: number }) {
  const [deliveries, setDeliveries] = useState<WebhookDeliveryResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    webhookService.getDeliveries(webhookId, 0, 10)
      .then(res => setDeliveries(res.data ?? []))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [webhookId]);

  if (loading) return <Typography variant="body2" color="text.secondary" sx={{ p: 1 }}>Loading...</Typography>;
  if (!deliveries.length) return <Typography variant="body2" color="text.secondary" sx={{ p: 1 }}>No deliveries yet.</Typography>;

  return (
    <Table size="small">
      <TableHead>
        <TableRow>
          <TableCell>Event</TableCell>
          <TableCell>Status</TableCell>
          <TableCell>HTTP</TableCell>
          <TableCell>Time (ms)</TableCell>
          <TableCell>Attempts</TableCell>
          <TableCell>Delivered At</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {deliveries.map(d => (
          <TableRow key={d.id}>
            <TableCell><code>{d.eventType}</code></TableCell>
            <TableCell><DeliveryStatusChip status={d.deliveryStatus} /></TableCell>
            <TableCell>
              {d.responseStatus
                ? <Chip label={d.responseStatus} size="small" color={d.responseStatus < 300 ? 'success' : 'error'} />
                : '—'}
            </TableCell>
            <TableCell>{d.responseTimeMs ?? '—'}</TableCell>
            <TableCell>{d.attemptCount}</TableCell>
            <TableCell>{d.deliveredAt ? new Date(d.deliveredAt).toLocaleString() : '—'}</TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}

export default function WebhooksPage() {
  const [webhooks, setWebhooks] = useState<WebhookEndpointResponse[]>([]);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState<WebhookEndpointRequest>(defaultForm);
  const [expandedRow, setExpandedRow] = useState<number | null>(null);
  const [testResult, setTestResult] = useState<{ id: number; delivery: WebhookDeliveryResponse } | null>(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    webhookService.list().then(setWebhooks).catch(() => setError('Failed to load webhooks'));
  }, []);

  useEffect(() => { load(); }, [load]);

  const openCreate = () => {
    setForm(defaultForm);
    setEditingId(null);
    setDialogOpen(true);
  };

  const openEdit = (w: WebhookEndpointResponse) => {
    setForm({
      name: w.name,
      url: w.url,
      events: w.events,
      isActive: w.isActive,
      description: w.description ?? '',
      headers: w.headers,
      entityId: w.entityId,
    });
    setEditingId(w.id);
    setDialogOpen(true);
  };

  const handleSave = async () => {
    try {
      if (editingId) {
        await webhookService.update(editingId, form);
      } else {
        await webhookService.create(form);
      }
      setDialogOpen(false);
      load();
    } catch (e: any) {
      setError(e.message ?? 'Save failed');
    }
  };

  const handleDelete = async (id: number) => {
    if (!confirm('Delete this webhook?')) return;
    try {
      await webhookService.delete(id);
      load();
    } catch (e: any) {
      setError(e.message ?? 'Delete failed');
    }
  };

  const handleTest = async (id: number) => {
    try {
      const delivery = await webhookService.test(id);
      setTestResult({ id, delivery });
    } catch (e: any) {
      setError(e.message ?? 'Test failed');
    }
  };

  return (
    <Box sx={{ p: 3 }}>
      <Stack direction="row" alignItems="center" justifyContent="space-between" mb={3}>
        <Stack direction="row" alignItems="center" gap={1}>
          <WebhookIcon color="primary" />
          <Typography variant="h5" fontWeight={600}>Webhooks</Typography>
        </Stack>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>
          Add Webhook
        </Button>
      </Stack>

      {error && <Alert severity="error" onClose={() => setError('')} sx={{ mb: 2 }}>{error}</Alert>}

      {testResult && (
        <Alert
          severity={testResult.delivery.deliveryStatus === 'SUCCESS' ? 'success' : 'warning'}
          onClose={() => setTestResult(null)}
          sx={{ mb: 2 }}
        >
          Test delivery {testResult.delivery.deliveryStatus.toLowerCase()} — HTTP {testResult.delivery.responseStatus ?? 'N/A'}, {testResult.delivery.responseTimeMs ?? '?'}ms
        </Alert>
      )}

      {webhooks.length === 0 ? (
        <Paper sx={{ p: 6, textAlign: 'center' }}>
          <WebhookIcon sx={{ fontSize: 64, color: 'text.secondary', mb: 2 }} />
          <Typography variant="h6" color="text.secondary">No webhooks configured</Typography>
          <Typography variant="body2" color="text.secondary" mt={1}>
            Add a webhook to receive real-time notifications when events occur in your platform.
          </Typography>
          <Button variant="outlined" startIcon={<AddIcon />} onClick={openCreate} sx={{ mt: 2 }}>
            Add your first webhook
          </Button>
        </Paper>
      ) : (
        <TableContainer component={Paper}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell width={40} />
                <TableCell>Name</TableCell>
                <TableCell>URL</TableCell>
                <TableCell>Events</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Deliveries</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {webhooks.map(w => (
                <React.Fragment key={w.id}>
                  <TableRow hover>
                    <TableCell>
                      <IconButton size="small" onClick={() => setExpandedRow(expandedRow === w.id ? null : w.id)}>
                        {expandedRow === w.id ? <CollapseIcon /> : <ExpandIcon />}
                      </IconButton>
                    </TableCell>
                    <TableCell>
                      <Typography fontWeight={500}>{w.name}</Typography>
                      {w.description && <Typography variant="caption" color="text.secondary">{w.description}</Typography>}
                    </TableCell>
                    <TableCell>
                      <Typography variant="body2" sx={{ fontFamily: 'monospace', maxWidth: 250, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                        {w.url}
                      </Typography>
                    </TableCell>
                    <TableCell>
                      <Stack direction="row" flexWrap="wrap" gap={0.5}>
                        {w.events.slice(0, 3).map(e => <Chip key={e} label={e} size="small" variant="outlined" />)}
                        {w.events.length > 3 && <Chip label={`+${w.events.length - 3}`} size="small" />}
                      </Stack>
                    </TableCell>
                    <TableCell>
                      <Chip label={w.isActive ? 'Active' : 'Inactive'} color={w.isActive ? 'success' : 'default'} size="small" />
                    </TableCell>
                    <TableCell>
                      {w.totalDeliveries !== undefined && (
                        <Stack direction="row" gap={1}>
                          <Chip label={`✓ ${w.successfulDeliveries ?? 0}`} color="success" size="small" variant="outlined" />
                          <Chip label={`✗ ${w.failedDeliveries ?? 0}`} color="error" size="small" variant="outlined" />
                        </Stack>
                      )}
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Test webhook">
                        <IconButton size="small" onClick={() => handleTest(w.id)} color="primary">
                          <TestIcon />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEdit(w)}>
                          <EditIcon />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" onClick={() => handleDelete(w.id)} color="error">
                          <DeleteIcon />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell colSpan={7} sx={{ p: 0, border: 0 }}>
                      <Collapse in={expandedRow === w.id} timeout="auto" unmountOnExit>
                        <Box sx={{ p: 2, bgcolor: 'grey.50' }}>
                          <Stack direction="row" alignItems="center" gap={1} mb={1}>
                            <HistoryIcon fontSize="small" color="action" />
                            <Typography variant="subtitle2">Delivery History (last 10)</Typography>
                          </Stack>
                          <DeliveryHistoryPanel webhookId={w.id} />
                        </Box>
                      </Collapse>
                    </TableCell>
                  </TableRow>
                </React.Fragment>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Create/Edit Dialog */}
      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>{editingId ? 'Edit Webhook' : 'Add Webhook'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            <TextField
              label="Name"
              value={form.name}
              onChange={e => setForm(f => ({ ...f, name: e.target.value }))}
              fullWidth
              required
            />
            <TextField
              label="URL"
              value={form.url}
              onChange={e => setForm(f => ({ ...f, url: e.target.value }))}
              fullWidth
              required
              placeholder="https://example.com/webhook"
              helperText="HTTPS endpoint that will receive POST requests"
            />
            <Box>
              <Typography variant="body2" gutterBottom>Events</Typography>
              <Select
                multiple
                value={form.events}
                onChange={e => setForm(f => ({ ...f, events: e.target.value as string[] }))}
                fullWidth
                size="small"
                renderValue={(selected) => (
                  <Stack direction="row" flexWrap="wrap" gap={0.5}>
                    {(selected as string[]).map(e => <Chip key={e} label={e} size="small" />)}
                  </Stack>
                )}
              >
                {WEBHOOK_EVENTS.map(ev => (
                  <MenuItem key={ev} value={ev}>{ev}</MenuItem>
                ))}
              </Select>
            </Box>
            <TextField
              label="Description (optional)"
              value={form.description ?? ''}
              onChange={e => setForm(f => ({ ...f, description: e.target.value }))}
              fullWidth
              multiline
              rows={2}
            />
            <FormControlLabel
              control={
                <Switch
                  checked={form.isActive ?? true}
                  onChange={e => setForm(f => ({ ...f, isActive: e.target.checked }))}
                />
              }
              label="Active"
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button onClick={handleSave} variant="contained" disabled={!form.name || !form.url || !form.events.length}>
            {editingId ? 'Update' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
