import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box, Typography, Card, CardContent, TextField, Button, Alert, CircularProgress,
} from '@mui/material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { logout } from '@/store/authSlice';
import { authService } from '@/services/authService';

export default function ChangePasswordPage() {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { passwordExpired } = useAppSelector((state) => state.auth);
  const [oldPassword, setOldPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setMessage(null);

    if (newPassword !== confirmPassword) {
      setMessage({ type: 'error', text: 'New passwords do not match' });
      return;
    }

    setLoading(true);
    try {
      await authService.changePassword(oldPassword, newPassword);
      if (passwordExpired) {
        // After changing an expired password, force re-login with fresh tokens
        dispatch(logout());
        navigate('/login', { replace: true });
      } else {
        setMessage({ type: 'success', text: 'Password changed successfully' });
        setOldPassword('');
        setNewPassword('');
        setConfirmPassword('');
      }
    } catch (err) {
      setMessage({ type: 'error', text: (err as { message?: string })?.message || 'Failed to change password' });
    } finally {
      setLoading(false);
    }
  };

  return (
    <Box>
      <Typography variant="h5" sx={{ mb: 3 }}>Change Password</Typography>
      <Card sx={{ maxWidth: 500 }}>
        <CardContent>
          {passwordExpired && (
            <Alert severity="warning" sx={{ mb: 2 }}>
              Your password has expired. Please set a new password to continue.
            </Alert>
          )}
          {message && <Alert severity={message.type} sx={{ mb: 2 }}>{message.text}</Alert>}
          <Box component="form" onSubmit={handleSubmit}>
            <TextField label="Current Password" type="password" fullWidth required margin="normal"
              value={oldPassword} onChange={(e) => setOldPassword(e.target.value)} />
            <TextField label="New Password" type="password" fullWidth required margin="normal"
              value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
            <TextField label="Confirm New Password" type="password" fullWidth required margin="normal"
              value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} />
            <Button type="submit" variant="contained" fullWidth sx={{ mt: 2 }} disabled={loading}>
              {loading ? <CircularProgress size={20} /> : 'Change Password'}
            </Button>
          </Box>
        </CardContent>
      </Card>
    </Box>
  );
}
