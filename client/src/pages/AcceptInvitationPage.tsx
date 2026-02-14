import { useState, useEffect, type FormEvent } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Box, Card, CardContent, TextField, Button, Typography,
  Alert, CircularProgress,
} from '@mui/material';
import { invitationService } from '@/services/invitationService';
import type { InvitationResponse } from '@/types';

export default function AcceptInvitationPage() {
  const { token } = useParams<{ token: string }>();
  const navigate = useNavigate();
  const [invitation, setInvitation] = useState<InvitationResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState({ username: '', password: '', firstName: '', lastName: '' });

  useEffect(() => {
    if (!token) return;
    invitationService.getByToken(token)
      .then(setInvitation)
      .catch(() => setError('Invalid or expired invitation'))
      .finally(() => setLoading(false));
  }, [token]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!token) return;
    setSubmitting(true);
    setError(null);
    try {
      const auth = await invitationService.accept(token, form);
      localStorage.setItem('platform_token', auth.token);
      navigate('/entities', { replace: true });
      window.location.reload();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to accept invitation');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center' }}><CircularProgress /></Box>;

  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: 'grey.100' }}>
      <Card sx={{ width: 440, maxWidth: '90vw' }}>
        <CardContent sx={{ p: 4 }}>
          <Typography variant="h5" textAlign="center" gutterBottom>Accept Invitation</Typography>

          {invitation && invitation.status === 'PENDING' ? (
            <>
              <Typography variant="body2" color="text.secondary" textAlign="center" sx={{ mb: 3 }}>
                You've been invited to join the platform as <strong>{invitation.email}</strong>
              </Typography>
              {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
              <Box component="form" onSubmit={handleSubmit}>
                <TextField label="Username" fullWidth required margin="normal"
                  value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} />
                <TextField label="Password" type="password" fullWidth required margin="normal"
                  value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
                <TextField label="First Name" fullWidth margin="normal"
                  value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
                <TextField label="Last Name" fullWidth margin="normal"
                  value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
                <Button type="submit" variant="contained" fullWidth size="large" disabled={submitting} sx={{ mt: 2 }}>
                  {submitting ? <CircularProgress size={24} /> : 'Create Account'}
                </Button>
              </Box>
            </>
          ) : (
            <Alert severity="error">{error || 'This invitation is no longer valid.'}</Alert>
          )}
        </CardContent>
      </Card>
    </Box>
  );
}
