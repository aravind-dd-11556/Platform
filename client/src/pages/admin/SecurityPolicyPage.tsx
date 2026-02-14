import { useState, useEffect } from 'react';
import {
  Box, Typography, Card, CardContent, TextField, Switch, FormControlLabel,
  Button, Alert, CircularProgress,
} from '@mui/material';
import { securityPolicyService } from '@/services/securityPolicyService';
import type { SecurityPolicy } from '@/types';

export default function SecurityPolicyPage() {
  const [policy, setPolicy] = useState<SecurityPolicy | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  useEffect(() => {
    securityPolicyService.getPolicy().then(setPolicy).catch(() => setMessage({ type: 'error', text: 'Failed to load policy' })).finally(() => setLoading(false));
  }, []);

  const handleSave = async () => {
    if (!policy) return;
    setSaving(true);
    setMessage(null);
    try {
      const updated = await securityPolicyService.updatePolicy(policy);
      setPolicy(updated);
      setMessage({ type: 'success', text: 'Security policy updated' });
    } catch {
      setMessage({ type: 'error', text: 'Failed to save policy' });
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <Box sx={{ p: 3 }}><CircularProgress /></Box>;
  if (!policy) return <Alert severity="error">Failed to load security policy</Alert>;

  return (
    <Box>
      <Typography variant="h5" sx={{ mb: 3 }}>Security Policy</Typography>
      {message && <Alert severity={message.type} sx={{ mb: 2 }}>{message.text}</Alert>}
      <Card sx={{ mb: 3 }}>
        <CardContent>
          <Typography variant="h6" sx={{ mb: 2 }}>Password Rules</Typography>
          <TextField label="Min Password Length" type="number" size="small" sx={{ mr: 2, mb: 2, width: 200 }}
            value={policy.minPasswordLength} onChange={(e) => setPolicy({ ...policy, minPasswordLength: Number(e.target.value) })} />
          <TextField label="Password History Count" type="number" size="small" sx={{ mr: 2, mb: 2, width: 200 }}
            value={policy.passwordHistoryCount} onChange={(e) => setPolicy({ ...policy, passwordHistoryCount: Number(e.target.value) })} />
          <TextField label="Password Expiry (days)" type="number" size="small" sx={{ mr: 2, mb: 2, width: 200 }}
            value={policy.passwordExpiryDays ?? ''} onChange={(e) => setPolicy({ ...policy, passwordExpiryDays: e.target.value ? Number(e.target.value) : undefined })} />
          <Box>
            <FormControlLabel control={<Switch checked={policy.requireUppercase} onChange={(e) => setPolicy({ ...policy, requireUppercase: e.target.checked })} />} label="Require uppercase" />
            <FormControlLabel control={<Switch checked={policy.requireLowercase} onChange={(e) => setPolicy({ ...policy, requireLowercase: e.target.checked })} />} label="Require lowercase" />
            <FormControlLabel control={<Switch checked={policy.requireDigit} onChange={(e) => setPolicy({ ...policy, requireDigit: e.target.checked })} />} label="Require digit" />
            <FormControlLabel control={<Switch checked={policy.requireSpecialChar} onChange={(e) => setPolicy({ ...policy, requireSpecialChar: e.target.checked })} />} label="Require special char" />
          </Box>
        </CardContent>
      </Card>
      <Card sx={{ mb: 3 }}>
        <CardContent>
          <Typography variant="h6" sx={{ mb: 2 }}>Account Lockout</Typography>
          <TextField label="Max Login Attempts" type="number" size="small" sx={{ mr: 2, mb: 2, width: 200 }}
            value={policy.maxLoginAttempts} onChange={(e) => setPolicy({ ...policy, maxLoginAttempts: Number(e.target.value) })} />
          <TextField label="Lockout Duration (mins)" type="number" size="small" sx={{ mr: 2, mb: 2, width: 200 }}
            value={policy.lockoutDurationMins} onChange={(e) => setPolicy({ ...policy, lockoutDurationMins: Number(e.target.value) })} />
          <TextField label="Session Timeout (mins)" type="number" size="small" sx={{ mr: 2, mb: 2, width: 200 }}
            value={policy.sessionTimeoutMins} onChange={(e) => setPolicy({ ...policy, sessionTimeoutMins: Number(e.target.value) })} />
        </CardContent>
      </Card>
      <Button variant="contained" onClick={handleSave} disabled={saving}>
        {saving ? <CircularProgress size={20} /> : 'Save Policy'}
      </Button>
    </Box>
  );
}
