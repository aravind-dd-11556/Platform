import { useState, useEffect } from 'react';
import {
  Box, Typography, Button, Card, CardContent, TextField,
  Table, TableHead, TableRow, TableCell, TableBody,
  Dialog, DialogTitle, DialogContent, DialogActions,
  Alert, IconButton, Chip,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import ContentCopyIcon from '@mui/icons-material/ContentCopy';
import { apiKeyService } from '@/services/apiKeyService';
import type { ApiKeyResponse } from '@/types';

export default function ApiKeysPage() {
  const [keys, setKeys] = useState<ApiKeyResponse[]>([]);
  const [showCreate, setShowCreate] = useState(false);
  const [name, setName] = useState('');
  const [newKey, setNewKey] = useState<string | null>(null);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadKeys = () => apiKeyService.listMine().then(setKeys).catch(() => {});
  useEffect(() => { loadKeys(); }, []);

  const handleCreate = async () => {
    try {
      const result = await apiKeyService.create({ name });
      setNewKey(result.plainTextKey ?? null);
      setShowCreate(false);
      setName('');
      loadKeys();
    } catch {
      setMessage({ type: 'error', text: 'Failed to create API key' });
    }
  };

  const handleRevoke = async (id: number) => {
    try {
      await apiKeyService.revoke(id);
      loadKeys();
    } catch {
      setMessage({ type: 'error', text: 'Failed to revoke API key' });
    }
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">API Keys</Typography>
        <Button variant="contained" onClick={() => setShowCreate(true)}>Create API Key</Button>
      </Box>

      {message && <Alert severity={message.type} sx={{ mb: 2 }} onClose={() => setMessage(null)}>{message.text}</Alert>}

      {newKey && (
        <Alert severity="success" sx={{ mb: 2 }} action={
          <IconButton size="small" onClick={() => { navigator.clipboard.writeText(newKey); }}>
            <ContentCopyIcon fontSize="small" />
          </IconButton>
        }>
          <Typography variant="body2"><strong>New API Key (copy now, won't be shown again):</strong></Typography>
          <Typography variant="body2" sx={{ fontFamily: 'monospace', wordBreak: 'break-all' }}>{newKey}</Typography>
        </Alert>
      )}

      <Card>
        <CardContent sx={{ p: 0 }}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Name</TableCell>
                <TableCell>Prefix</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Usage</TableCell>
                <TableCell>Created</TableCell>
                <TableCell>Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {keys.map((key) => (
                <TableRow key={key.id}>
                  <TableCell>{key.name}</TableCell>
                  <TableCell sx={{ fontFamily: 'monospace' }}>pk_{key.keyPrefix}...</TableCell>
                  <TableCell><Chip label={key.status} size="small" color={key.status === 'ACTIVE' ? 'success' : 'default'} /></TableCell>
                  <TableCell>{key.usageCount}</TableCell>
                  <TableCell>{new Date(key.createdAt).toLocaleDateString()}</TableCell>
                  <TableCell>
                    {key.status === 'ACTIVE' && (
                      <IconButton size="small" color="error" onClick={() => handleRevoke(key.id)}>
                        <DeleteIcon fontSize="small" />
                      </IconButton>
                    )}
                  </TableCell>
                </TableRow>
              ))}
              {keys.length === 0 && (
                <TableRow><TableCell colSpan={6} align="center">No API keys</TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={showCreate} onClose={() => setShowCreate(false)}>
        <DialogTitle>Create API Key</DialogTitle>
        <DialogContent>
          <TextField label="Key Name" fullWidth margin="normal" value={name} onChange={(e) => setName(e.target.value)} />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setShowCreate(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate} disabled={!name.trim()}>Create</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
