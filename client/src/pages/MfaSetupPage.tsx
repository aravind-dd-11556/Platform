import { useState } from 'react';
import {
  Box, Typography, Card, CardContent, TextField, Button,
  Alert, CircularProgress, Stepper, Step, StepLabel, Paper,
} from '@mui/material';
import { mfaService } from '@/services/mfaService';
import type { MfaSetupResponse } from '@/types';

export default function MfaSetupPage() {
  const [step, setStep] = useState(0);
  const [setup, setSetup] = useState<MfaSetupResponse | null>(null);
  const [code, setCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const handleSetup = async () => {
    setLoading(true);
    try {
      const result = await mfaService.setup();
      setSetup(result);
      setStep(1);
    } catch {
      setMessage({ type: 'error', text: 'Failed to initiate MFA setup' });
    } finally {
      setLoading(false);
    }
  };

  const handleEnable = async () => {
    setLoading(true);
    setMessage(null);
    try {
      await mfaService.enable(code);
      setStep(2);
      setMessage({ type: 'success', text: 'MFA has been enabled!' });
    } catch {
      setMessage({ type: 'error', text: 'Invalid code. Please try again.' });
    } finally {
      setLoading(false);
    }
  };

  const handleDisable = async () => {
    const disableCode = prompt('Enter your TOTP code to disable MFA:');
    if (!disableCode) return;
    try {
      await mfaService.disable(disableCode);
      setStep(0);
      setSetup(null);
      setMessage({ type: 'success', text: 'MFA has been disabled' });
    } catch {
      setMessage({ type: 'error', text: 'Failed to disable MFA. Invalid code.' });
    }
  };

  return (
    <Box>
      <Typography variant="h5" sx={{ mb: 3 }}>Multi-Factor Authentication</Typography>

      {message && <Alert severity={message.type} sx={{ mb: 2 }}>{message.text}</Alert>}

      <Stepper activeStep={step} sx={{ mb: 4 }}>
        <Step><StepLabel>Start Setup</StepLabel></Step>
        <Step><StepLabel>Scan QR Code</StepLabel></Step>
        <Step><StepLabel>Verified</StepLabel></Step>
      </Stepper>

      {step === 0 && (
        <Card sx={{ maxWidth: 500 }}>
          <CardContent>
            <Typography variant="body1" sx={{ mb: 2 }}>
              Add an extra layer of security by enabling two-factor authentication.
              You'll need an authenticator app like Google Authenticator or Authy.
            </Typography>
            <Button variant="contained" onClick={handleSetup} disabled={loading}>
              {loading ? <CircularProgress size={20} /> : 'Set Up MFA'}
            </Button>
          </CardContent>
        </Card>
      )}

      {step === 1 && setup && (
        <Card sx={{ maxWidth: 500 }}>
          <CardContent>
            <Typography variant="body1" sx={{ mb: 2 }}>
              Scan this QR code with your authenticator app, or manually enter the secret key.
            </Typography>
            <Paper sx={{ p: 2, mb: 2, bgcolor: 'grey.50', textAlign: 'center' }}>
              <Typography variant="caption" color="text.secondary">QR Code URI (paste in authenticator):</Typography>
              <Typography variant="body2" sx={{ fontFamily: 'monospace', wordBreak: 'break-all', mt: 1 }}>
                {setup.qrCodeUri}
              </Typography>
            </Paper>
            <Paper sx={{ p: 2, mb: 2, bgcolor: 'grey.50' }}>
              <Typography variant="caption" color="text.secondary">Secret Key:</Typography>
              <Typography variant="body2" sx={{ fontFamily: 'monospace', letterSpacing: 2 }}>{setup.secret}</Typography>
            </Paper>
            <Typography variant="body2" sx={{ mb: 2 }}>Save these backup codes in a safe place:</Typography>
            <Paper sx={{ p: 2, mb: 2, bgcolor: 'grey.50' }}>
              {setup.backupCodes.map((c, i) => (
                <Typography key={i} variant="body2" sx={{ fontFamily: 'monospace' }}>{c}</Typography>
              ))}
            </Paper>
            <TextField label="Enter 6-digit code from app" fullWidth margin="normal"
              value={code} onChange={(e) => setCode(e.target.value)}
              inputProps={{ maxLength: 6 }} />
            <Button variant="contained" onClick={handleEnable} disabled={loading || code.length < 6} fullWidth sx={{ mt: 1 }}>
              {loading ? <CircularProgress size={20} /> : 'Verify & Enable'}
            </Button>
          </CardContent>
        </Card>
      )}

      {step === 2 && (
        <Card sx={{ maxWidth: 500 }}>
          <CardContent>
            <Alert severity="success" sx={{ mb: 2 }}>MFA is enabled on your account.</Alert>
            <Button variant="outlined" color="error" onClick={handleDisable}>
              Disable MFA
            </Button>
          </CardContent>
        </Card>
      )}
    </Box>
  );
}
