import { useState, useEffect } from 'react';
import {
  Box, Typography, Button, Card, CardContent, TextField,
  Table, TableHead, TableRow, TableCell, TableBody,
  Dialog, DialogTitle, DialogContent, DialogActions,
  Alert, IconButton, Chip,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import { invitationService } from '@/services/invitationService';
import type { InvitationResponse } from '@/types';

export default function UserInvitationsPage() {
  const [invitations, setInvitations] = useState<InvitationResponse[]>([]);
  const [showInvite, setShowInvite] = useState(false);
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadInvitations = () => invitationService.list().then(setInvitations).catch(() => {});
  useEffect(() => { loadInvitations(); }, []);

  const handleInvite = async () => {
    try {
      await invitationService.invite({ email });
      setShowInvite(false);
      setEmail('');
      setMessage({ type: 'success', text: `Invitation sent to ${email}` });
      loadInvitations();
    } catch {
      setMessage({ type: 'error', text: 'Failed to send invitation' });
    }
  };

  const handleCancel = async (id: number) => {
    try {
      await invitationService.cancel(id);
      loadInvitations();
    } catch {
      setMessage({ type: 'error', text: 'Failed to cancel invitation' });
    }
  };

  const statusColor = (status: string) => {
    switch (status) {
      case 'PENDING': return 'warning';
      case 'ACCEPTED': return 'success';
      case 'EXPIRED': return 'default';
      case 'CANCELLED': return 'error';
      default: return 'default';
    }
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">User Invitations</Typography>
        <Button variant="contained" onClick={() => setShowInvite(true)}>Invite User</Button>
      </Box>

      {message && <Alert severity={message.type} sx={{ mb: 2 }} onClose={() => setMessage(null)}>{message.text}</Alert>}

      <Card>
        <CardContent sx={{ p: 0 }}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Email</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Expires</TableCell>
                <TableCell>Created</TableCell>
                <TableCell>Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {invitations.map((inv) => (
                <TableRow key={inv.id}>
                  <TableCell>{inv.email}</TableCell>
                  <TableCell><Chip label={inv.status} size="small" color={statusColor(inv.status) as 'warning' | 'success' | 'default' | 'error'} /></TableCell>
                  <TableCell>{new Date(inv.expiresAt).toLocaleDateString()}</TableCell>
                  <TableCell>{new Date(inv.createdAt).toLocaleDateString()}</TableCell>
                  <TableCell>
                    {inv.status === 'PENDING' && (
                      <IconButton size="small" color="error" onClick={() => handleCancel(inv.id)}>
                        <DeleteIcon fontSize="small" />
                      </IconButton>
                    )}
                  </TableCell>
                </TableRow>
              ))}
              {invitations.length === 0 && (
                <TableRow><TableCell colSpan={5} align="center">No invitations</TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={showInvite} onClose={() => setShowInvite(false)}>
        <DialogTitle>Invite User</DialogTitle>
        <DialogContent>
          <TextField label="Email Address" type="email" fullWidth margin="normal"
            value={email} onChange={(e) => setEmail(e.target.value)} />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setShowInvite(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleInvite} disabled={!email.trim()}>Send Invitation</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
