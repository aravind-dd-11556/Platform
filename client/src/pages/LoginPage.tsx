import { useState, useEffect, type FormEvent } from 'react';
import { useNavigate, Link as RouterLink } from 'react-router-dom';
import {
  Box, Card, CardContent, TextField, Button, Typography,
  Alert, Link, CircularProgress, Divider,
} from '@mui/material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { login, verifyMfa, clearAuthError, clearMfaState } from '@/store/authSlice';
import { oauthService } from '@/services/oauthService';
import type { AuthConfig } from '@/types';

export default function LoginPage() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { loading, error, mfaRequired, mfaToken } = useAppSelector((state) => state.auth);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [mfaCode, setMfaCode] = useState('');
  const [authConfig, setAuthConfig] = useState<AuthConfig | null>(null);

  useEffect(() => {
    oauthService.getAuthConfig().then(setAuthConfig).catch(() => {});
    return () => { dispatch(clearMfaState()); };
  }, [dispatch]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    dispatch(clearAuthError());
    try {
      const result = await dispatch(login({ username, password })).unwrap();
      if (!result.mfaRequired) {
        if (result.passwordExpired) {
          navigate('/settings/change-password', { replace: true });
        } else {
          navigate('/entities', { replace: true });
        }
      }
    } catch {
      // error is set in slice
    }
  };

  const handleMfaSubmit = async (e: FormEvent) => {
    e.preventDefault();
    dispatch(clearAuthError());
    if (!mfaToken) return;
    try {
      const result = await dispatch(verifyMfa({ mfaToken, code: mfaCode })).unwrap();
      if (result.passwordExpired) {
        navigate('/settings/change-password', { replace: true });
      } else {
        navigate('/entities', { replace: true });
      }
    } catch {
      // error is set in slice
    }
  };

  const handleOAuth = async (provider: string) => {
    try {
      const redirectUri = `${window.location.origin}/oauth-callback`;
      const url = await oauthService.getAuthorizationUrl(provider, redirectUri);
      window.location.href = url;
    } catch {
      // ignore
    }
  };

  // MFA verification step
  if (mfaRequired) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: 'grey.100' }}>
        <Card sx={{ width: 400, maxWidth: '90vw' }}>
          <CardContent sx={{ p: 4 }}>
            <Typography variant="h5" textAlign="center" gutterBottom>
              Two-Factor Authentication
            </Typography>
            <Typography variant="body2" color="text.secondary" textAlign="center" sx={{ mb: 3 }}>
              Enter the 6-digit code from your authenticator app
            </Typography>
            {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
            <Box component="form" onSubmit={handleMfaSubmit}>
              <TextField
                label="Authentication Code"
                fullWidth required autoFocus margin="normal"
                value={mfaCode}
                onChange={(e) => setMfaCode(e.target.value)}
                inputProps={{ maxLength: 8, style: { letterSpacing: '0.3em', textAlign: 'center', fontSize: '1.2rem' } }}
                placeholder="000000"
              />
              <Button type="submit" variant="contained" fullWidth size="large" disabled={loading} sx={{ mt: 2, mb: 2 }}>
                {loading ? <CircularProgress size={24} /> : 'Verify'}
              </Button>
            </Box>
            <Typography variant="body2" color="text.secondary" textAlign="center">
              You can also use a backup code
            </Typography>
            <Button variant="text" size="small" fullWidth sx={{ mt: 1 }}
              onClick={() => { dispatch(clearMfaState()); setMfaCode(''); }}>
              Back to login
            </Button>
          </CardContent>
        </Card>
      </Box>
    );
  }

  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: 'grey.100' }}>
      <Card sx={{ width: 400, maxWidth: '90vw' }}>
        <CardContent sx={{ p: 4 }}>
          <Typography variant="h5" textAlign="center" gutterBottom>
            Universal SaaS Platform
          </Typography>
          <Typography variant="body2" color="text.secondary" textAlign="center" sx={{ mb: 3 }}>
            Sign in to your account
          </Typography>

          {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

          <Box component="form" onSubmit={handleSubmit}>
            <TextField label="Username or Email" fullWidth required autoFocus margin="normal"
              value={username} onChange={(e) => setUsername(e.target.value)} />
            <TextField label="Password" type="password" fullWidth required margin="normal"
              value={password} onChange={(e) => setPassword(e.target.value)} />
            <Button type="submit" variant="contained" fullWidth size="large" disabled={loading} sx={{ mt: 2, mb: 2 }}>
              {loading ? <CircularProgress size={24} /> : 'Sign In'}
            </Button>
          </Box>

          {authConfig && authConfig.oauthProviders.length > 0 && (
            <>
              <Divider sx={{ my: 2 }}>or</Divider>
              {authConfig.oauthProviders.map((provider) => (
                <Button key={provider} variant="outlined" fullWidth sx={{ mb: 1, textTransform: 'capitalize' }}
                  onClick={() => handleOAuth(provider)}>
                  Sign in with {provider}
                </Button>
              ))}
            </>
          )}

          <Typography variant="body2" textAlign="center" sx={{ mt: 1 }}>
            Don&apos;t have an account?{' '}
            <Link component={RouterLink} to="/register">Register</Link>
          </Typography>
        </CardContent>
      </Card>
    </Box>
  );
}
