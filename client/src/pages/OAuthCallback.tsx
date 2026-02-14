import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Box, CircularProgress, Typography, Alert } from '@mui/material';
import { oauthService } from '@/services/oauthService';

export default function OAuthCallback() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const code = searchParams.get('code');
    const state = searchParams.get('state');
    const errorParam = searchParams.get('error');

    if (errorParam) {
      setError(`OAuth error: ${errorParam}`);
      return;
    }

    if (!code) {
      setError('No authorization code received');
      return;
    }

    // Determine provider from URL path (e.g., /oauth-callback?code=...&state=...)
    // The state parameter encodes the tenant info; provider is not in the URL,
    // so we try each known provider. In practice, store provider in localStorage before redirect.
    const provider = localStorage.getItem('oauth_provider') || 'google';
    const redirectUri = `${window.location.origin}/oauth-callback`;

    oauthService.handleCallback(provider, code, redirectUri, state || undefined)
      .then((auth) => {
        // Store token and redirect
        localStorage.setItem('platform_token', auth.token);
        localStorage.removeItem('oauth_provider');
        navigate('/entities', { replace: true });
        window.location.reload();
      })
      .catch((err) => {
        setError((err as { message?: string })?.message || 'OAuth login failed');
      });
  }, [searchParams, navigate]);

  if (error) {
    return (
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <Alert severity="error" sx={{ maxWidth: 400 }}>{error}</Alert>
      </Box>
    );
  }

  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center' }}>
      <CircularProgress />
      <Typography sx={{ mt: 2 }}>Completing sign in...</Typography>
    </Box>
  );
}
