import React, { useEffect, useState } from 'react';
import {
  Box, Typography, Button, Paper, CircularProgress, Alert, Tabs, Tab,
  Table, TableBody, TableCell, TableContainer, TableHead, TableRow,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField,
  Chip, IconButton, Tooltip, MenuItem,
} from '@mui/material';
import { Add, Visibility, Check, Close, NotificationsActive } from '@mui/icons-material';
import { signatureService } from '../../services/signatureService';
import { documentService } from '../../services/documentService';
import {
  SignatureRequestResponse, SignatureRequestCreateRequest, DocumentUploadResponse,
} from '../../types';

const statusColors: Record<string, 'default' | 'warning' | 'success' | 'error' | 'info'> = {
  PENDING: 'warning',
  SIGNED: 'success',
  COMPLETED: 'success',
  DECLINED: 'error',
  CANCELLED: 'default',
  EXPIRED: 'default',
};

const SignatureRequestsPage: React.FC = () => {
  const [tab, setTab] = useState(0);
  const [sentRequests, setSentRequests] = useState<SignatureRequestResponse[]>([]);
  const [pendingRequests, setPendingRequests] = useState<SignatureRequestResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [documents, setDocuments] = useState<DocumentUploadResponse[]>([]);
  const [newReq, setNewReq] = useState<SignatureRequestCreateRequest>({
    documentId: 0,
    title: '',
    signingType: 'PARALLEL',
    signers: [{ userId: 0 }],
  });

  const [detailOpen, setDetailOpen] = useState(false);
  const [selectedReq, setSelectedReq] = useState<SignatureRequestResponse | null>(null);

  const [signOpen, setSignOpen] = useState(false);
  const [signData, setSignData] = useState('');
  const [signType, setSignType] = useState('TYPED');

  const [declineOpen, setDeclineOpen] = useState(false);
  const [declineReason, setDeclineReason] = useState('');

  const loadData = async () => {
    try {
      setLoading(true);
      const [sent, pending] = await Promise.all([
        signatureService.listMyRequests(),
        signatureService.listPending(),
      ]);
      setSentRequests(sent);
      setPendingRequests(pending);
      setError(null);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const handleCreateOpen = async () => {
    try {
      const docs = await documentService.list();
      setDocuments(docs);
      setCreateOpen(true);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load documents');
    }
  };

  const handleCreate = async () => {
    try {
      await signatureService.createRequest(newReq);
      setCreateOpen(false);
      setNewReq({ documentId: 0, title: '', signingType: 'PARALLEL', signers: [{ userId: 0 }] });
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Create failed');
    }
  };

  const handleViewDetail = async (id: number) => {
    try {
      const detail = await signatureService.getRequest(id);
      setSelectedReq(detail);
      setDetailOpen(true);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Failed to load details');
    }
  };

  const handleSign = async () => {
    if (!selectedReq) return;
    try {
      await signatureService.sign(selectedReq.id, signData, signType);
      setSignOpen(false);
      setSignData('');
      setDetailOpen(false);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Sign failed');
    }
  };

  const handleDecline = async () => {
    if (!selectedReq) return;
    try {
      await signatureService.decline(selectedReq.id, declineReason);
      setDeclineOpen(false);
      setDeclineReason('');
      setDetailOpen(false);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Decline failed');
    }
  };

  const handleCancel = async (id: number) => {
    if (!window.confirm('Cancel this signature request?')) return;
    try {
      await signatureService.cancel(id);
      loadData();
    } catch (err) {
      setError((err as { message?: string })?.message || 'Cancel failed');
    }
  };

  const handleReminder = async (requestId: number, signatureId: number) => {
    try {
      await signatureService.sendReminder(requestId, signatureId);
      if (selectedReq) handleViewDetail(selectedReq.id);
    } catch (err) {
      setError((err as { message?: string })?.message || 'Reminder failed');
    }
  };

  const currentList = tab === 0 ? sentRequests : pendingRequests;

  return (
    <Box sx={{ p: 3 }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">E-Signatures</Typography>
        <Button variant="contained" startIcon={<Add />} onClick={handleCreateOpen}>
          New Request
        </Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}>
        <Tab label={`Sent (${sentRequests.length})`} />
        <Tab label={`Pending (${pendingRequests.length})`} />
      </Tabs>

      {loading ? (
        <Box sx={{ textAlign: 'center', py: 4 }}><CircularProgress /></Box>
      ) : (
        <TableContainer component={Paper}>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Title</TableCell>
                <TableCell>Document</TableCell>
                <TableCell>Type</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Signers</TableCell>
                <TableCell>Created</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {currentList.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7} sx={{ textAlign: 'center', py: 4 }}>
                    <Typography color="text.secondary">
                      {tab === 0 ? 'No signature requests sent.' : 'No pending signatures.'}
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                currentList.map(req => (
                  <TableRow key={req.id} hover>
                    <TableCell>{req.title || `Request #${req.id}`}</TableCell>
                    <TableCell>{req.documentName}</TableCell>
                    <TableCell><Chip label={req.signingType} size="small" variant="outlined" /></TableCell>
                    <TableCell>
                      <Chip label={req.requestStatus} size="small" color={statusColors[req.requestStatus] || 'default'} />
                    </TableCell>
                    <TableCell>
                      {req.signatures?.length || 0} signer(s)
                    </TableCell>
                    <TableCell>
                      <Typography variant="caption">{new Date(req.createdAt).toLocaleDateString()}</Typography>
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="View Details">
                        <IconButton size="small" onClick={() => handleViewDetail(req.id)}><Visibility /></IconButton>
                      </Tooltip>
                      {tab === 0 && req.requestStatus === 'PENDING' && (
                        <Tooltip title="Cancel">
                          <IconButton size="small" color="error" onClick={() => handleCancel(req.id)}><Close /></IconButton>
                        </Tooltip>
                      )}
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      {/* Create Request Dialog */}
      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>New Signature Request</DialogTitle>
        <DialogContent>
          <TextField
            label="Document"
            fullWidth
            margin="normal"
            select
            value={newReq.documentId || ''}
            onChange={e => setNewReq({ ...newReq, documentId: Number(e.target.value) })}
          >
            {documents.map(d => (
              <MenuItem key={d.id} value={d.id}>{d.fileName}</MenuItem>
            ))}
          </TextField>
          <TextField label="Title" fullWidth margin="normal" value={newReq.title || ''} onChange={e => setNewReq({ ...newReq, title: e.target.value })} />
          <TextField label="Message" fullWidth margin="normal" multiline rows={2} value={newReq.message || ''} onChange={e => setNewReq({ ...newReq, message: e.target.value })} />
          <TextField label="Signing Type" fullWidth margin="normal" select value={newReq.signingType || 'PARALLEL'} onChange={e => setNewReq({ ...newReq, signingType: e.target.value })}>
            <MenuItem value="PARALLEL">Parallel (all at once)</MenuItem>
            <MenuItem value="SEQUENTIAL">Sequential (in order)</MenuItem>
          </TextField>

          <Typography variant="subtitle2" sx={{ mt: 2, mb: 1 }}>Signers</Typography>
          {newReq.signers.map((s, i) => (
            <Box key={i} sx={{ display: 'flex', gap: 1, mb: 1 }}>
              <TextField label="User ID" type="number" size="small" value={s.userId || ''} onChange={e => {
                const signers = [...newReq.signers];
                signers[i] = { ...signers[i], userId: Number(e.target.value) };
                setNewReq({ ...newReq, signers });
              }} sx={{ flex: 1 }} />
              <TextField label="Email" size="small" value={s.email || ''} onChange={e => {
                const signers = [...newReq.signers];
                signers[i] = { ...signers[i], email: e.target.value };
                setNewReq({ ...newReq, signers });
              }} sx={{ flex: 1 }} />
              {newReq.signers.length > 1 && (
                <IconButton size="small" onClick={() => {
                  const signers = newReq.signers.filter((_, j) => j !== i);
                  setNewReq({ ...newReq, signers });
                }}><Close /></IconButton>
              )}
            </Box>
          ))}
          <Button size="small" onClick={() => setNewReq({ ...newReq, signers: [...newReq.signers, { userId: 0 }] })}>
            + Add Signer
          </Button>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleCreate} disabled={!newReq.documentId || !newReq.signers.some(s => s.userId > 0)}>
            Create
          </Button>
        </DialogActions>
      </Dialog>

      {/* Detail Dialog */}
      <Dialog open={detailOpen} onClose={() => setDetailOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>{selectedReq?.title || 'Signature Request'}</DialogTitle>
        <DialogContent>
          {selectedReq && (
            <Box>
              <Typography variant="body2" sx={{ mb: 1 }}>
                Document: <strong>{selectedReq.documentName}</strong>
              </Typography>
              <Typography variant="body2" sx={{ mb: 1 }}>
                Status: <Chip label={selectedReq.requestStatus} size="small" color={statusColors[selectedReq.requestStatus] || 'default'} />
              </Typography>
              {selectedReq.message && (
                <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>{selectedReq.message}</Typography>
              )}

              <Typography variant="subtitle2" sx={{ mt: 2, mb: 1 }}>Signers</Typography>
              {selectedReq.signatures?.map(sig => (
                <Box key={sig.id} sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', py: 1, borderBottom: '1px solid', borderColor: 'divider' }}>
                  <Box>
                    <Typography variant="body2">
                      User #{sig.signerUserId} {sig.signerEmail && `(${sig.signerEmail})`}
                      {selectedReq.signingType === 'SEQUENTIAL' && ` — Order: ${sig.signOrder}`}
                    </Typography>
                    <Chip label={sig.signerStatus} size="small" color={statusColors[sig.signerStatus] || 'default'} sx={{ mt: 0.5 }} />
                    {sig.signedAt && <Typography variant="caption" sx={{ ml: 1 }}>Signed: {new Date(sig.signedAt).toLocaleString()}</Typography>}
                    {sig.declineReason && <Typography variant="caption" color="error" sx={{ ml: 1 }}>Reason: {sig.declineReason}</Typography>}
                  </Box>
                  {sig.signerStatus === 'PENDING' && tab === 0 && (
                    <Tooltip title="Send Reminder">
                      <IconButton size="small" onClick={() => handleReminder(selectedReq.id, sig.id)}>
                        <NotificationsActive />
                      </IconButton>
                    </Tooltip>
                  )}
                </Box>
              ))}
            </Box>
          )}
        </DialogContent>
        <DialogActions>
          {tab === 1 && selectedReq?.requestStatus === 'PENDING' && (
            <>
              <Button color="error" onClick={() => { setDeclineOpen(true); }}>Decline</Button>
              <Button variant="contained" startIcon={<Check />} onClick={() => { setSignData(''); setSignType('TYPED'); setSignOpen(true); }}>Sign</Button>
            </>
          )}
          <Button onClick={() => setDetailOpen(false)}>Close</Button>
        </DialogActions>
      </Dialog>

      {/* Sign Dialog */}
      <Dialog open={signOpen} onClose={() => setSignOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Sign Document</DialogTitle>
        <DialogContent>
          <TextField label="Signature Type" fullWidth margin="normal" select value={signType} onChange={e => setSignType(e.target.value)}>
            <MenuItem value="TYPED">Typed</MenuItem>
            <MenuItem value="DRAWN">Drawn</MenuItem>
            <MenuItem value="IMAGE">Image</MenuItem>
          </TextField>
          <TextField
            label="Signature"
            fullWidth
            margin="normal"
            value={signData}
            onChange={e => setSignData(e.target.value)}
            helperText="Type your full name or paste signature data"
            required
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setSignOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSign} disabled={!signData}>Sign</Button>
        </DialogActions>
      </Dialog>

      {/* Decline Dialog */}
      <Dialog open={declineOpen} onClose={() => setDeclineOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Decline to Sign</DialogTitle>
        <DialogContent>
          <TextField label="Reason (optional)" fullWidth margin="normal" multiline rows={3} value={declineReason} onChange={e => setDeclineReason(e.target.value)} />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDeclineOpen(false)}>Cancel</Button>
          <Button variant="contained" color="error" onClick={handleDecline}>Decline</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default SignatureRequestsPage;
