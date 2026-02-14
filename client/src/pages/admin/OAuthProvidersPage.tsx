import { useState, useEffect } from 'react';
import {
  Box, Typography, Button, Card, CardContent, TextField,
  Table, TableHead, TableRow, TableCell, TableBody,
  Dialog, DialogTitle, DialogContent, DialogActions,
  Alert, IconButton, Chip,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import { oauthService } from '@/services/oauthService';
import type { OAuthProviderConfig } from '@/types';

export default function OAuthProvidersPage() {
  const [providers, setProviders] = useState<OAuthProviderConfig[]>([]);
  const [showAdd, setShowAdd] = useState(false);
  const [form, setForm] = useState({ providerName: '', clientId: '', clientSecret: '', scopes: '' });
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadProviders = () => oauthService.listProviders().then(setProviders).catch(() => {});
  useEffect(() => { loadProviders(); }, []);

  const handleAdd = async () => {
    try {
      await oauthService.createProvider({ ...form, enabled: true });
      setShowAdd(false);
      setForm({ providerName: '', clientId: '', clientSecret: '', scopes: '' });
      setMessage({ type: 'success', text: 'Provider added' });
      loadProviders();
    } catch {
      setMessage({ type: 'error', text: 'Failed to add provider' });
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await oauthService.deleteProvider(id);
      loadProviders();
    } catch {
      setMessage({ type: 'error', text: 'Failed to delete provider' });
    }
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">OAuth Providers</Typography>
        <Button variant="contained" onClick={() => setShowAdd(true)}>Add Provider</Button>
      </Box>

      {message && <Alert severity={message.type} sx={{ mb: 2 }} onClose={() => setMessage(null)}>{message.text}</Alert>}

      <Card>
        <CardContent sx={{ p: 0 }}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Provider</TableCell>
                <TableCell>Client ID</TableCell>
                <TableCell>Enabled</TableCell>
                <TableCell>Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {providers.map((p) => (
                <TableRow key={p.id}>
                  <TableCell sx={{ textTransform: 'capitalize' }}>{p.providerName}</TableCell>
                  <TableCell sx={{ fontFamily: 'monospace' }}>{p.clientId.substring(0, 20)}...</TableCell>
                  <TableCell><Chip label={p.enabled ? 'Yes' : 'No'} size="small" color={p.enabled ? 'success' : 'default'} /></TableCell>
                  <TableCell>
                    <IconButton size="small" color="error" onClick={() => handleDelete(p.id)}>
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </TableCell>
                </TableRow>
              ))}
              {providers.length === 0 && (
                <TableRow><TableCell colSpan={4} align="center">No OAuth providers configured</TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={showAdd} onClose={() => setShowAdd(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Add OAuth Provider</DialogTitle>
        <DialogContent>
          <TextField label="Provider Name" fullWidth margin="normal" placeholder="google, github, or microsoft"
            value={form.providerName} onChange={(e) => setForm({ ...form, providerName: e.target.value })} />
          <TextField label="Client ID" fullWidth margin="normal"
            value={form.clientId} onChange={(e) => setForm({ ...form, clientId: e.target.value })} />
          <TextField label="Client Secret" fullWidth margin="normal" type="password"
            value={form.clientSecret} onChange={(e) => setForm({ ...form, clientSecret: e.target.value })} />
          <TextField label="Scopes (optional)" fullWidth margin="normal"
            value={form.scopes} onChange={(e) => setForm({ ...form, scopes: e.target.value })} />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setShowAdd(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleAdd}
            disabled={!form.providerName.trim() || !form.clientId.trim() || !form.clientSecret.trim()}>
            Add
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
