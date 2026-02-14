import { useState, useEffect } from 'react';
import {
  Box, Typography, Button, Card, CardContent, TextField,
  Table, TableHead, TableRow, TableCell, TableBody,
  Dialog, DialogTitle, DialogContent, DialogActions,
  Alert, IconButton, Chip,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import { organizationService } from '@/services/organizationService';
import type { OrganizationResponse } from '@/types';

export default function OrganizationsPage() {
  const [orgs, setOrgs] = useState<OrganizationResponse[]>([]);
  const [showAdd, setShowAdd] = useState(false);
  const [form, setForm] = useState({ name: '', description: '' });
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadOrgs = () => organizationService.list().then(setOrgs).catch(() => {});
  useEffect(() => { loadOrgs(); }, []);

  const handleAdd = async () => {
    try {
      await organizationService.create({ name: form.name, description: form.description });
      setShowAdd(false);
      setForm({ name: '', description: '' });
      setMessage({ type: 'success', text: 'Organization created' });
      loadOrgs();
    } catch {
      setMessage({ type: 'error', text: 'Failed to create organization' });
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await organizationService.remove(id);
      loadOrgs();
    } catch {
      setMessage({ type: 'error', text: 'Failed to delete organization' });
    }
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Organizations</Typography>
        <Button variant="contained" onClick={() => setShowAdd(true)}>Add Organization</Button>
      </Box>

      {message && <Alert severity={message.type} sx={{ mb: 2 }} onClose={() => setMessage(null)}>{message.text}</Alert>}

      <Card>
        <CardContent sx={{ p: 0 }}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Name</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Created</TableCell>
                <TableCell>Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {orgs.map((org) => (
                <TableRow key={org.id}>
                  <TableCell>{org.name}</TableCell>
                  <TableCell>{org.orgType}</TableCell>
                  <TableCell><Chip label={org.status} size="small" color={org.status === 'ACTIVE' ? 'success' : 'default'} /></TableCell>
                  <TableCell>{new Date(org.createdAt).toLocaleDateString()}</TableCell>
                  <TableCell>
                    <IconButton size="small" color="error" onClick={() => handleDelete(org.id)}>
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </TableCell>
                </TableRow>
              ))}
              {orgs.length === 0 && (
                <TableRow><TableCell colSpan={5} align="center">No organizations</TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={showAdd} onClose={() => setShowAdd(false)}>
        <DialogTitle>Add Organization</DialogTitle>
        <DialogContent>
          <TextField label="Name" fullWidth margin="normal"
            value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <TextField label="Description" fullWidth margin="normal" multiline rows={2}
            value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setShowAdd(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleAdd} disabled={!form.name.trim()}>Create</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
