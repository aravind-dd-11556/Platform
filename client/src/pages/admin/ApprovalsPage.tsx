import { useState, useEffect } from 'react';
import {
  Box, Typography, Card, Table, TableHead, TableRow, TableCell, TableBody,
  Alert, CircularProgress, Chip, Button, TextField, Dialog,
  DialogTitle, DialogContent, DialogActions,
} from '@mui/material';
import RefreshIcon from '@mui/icons-material/Refresh';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import CancelIcon from '@mui/icons-material/Cancel';
import { approvalService } from '@/services/approvalService';
import type { ApprovalResponse } from '@/types';
import { useAppSelector } from '@/store/hooks';

const STATUS_COLORS: Record<string, 'warning' | 'success' | 'error' | 'default'> = {
  PENDING: 'warning',
  APPROVED: 'success',
  REJECTED: 'error',
  CANCELLED: 'default',
};

export default function ApprovalsPage() {
  const [approvals, setApprovals] = useState<ApprovalResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionDialog, setActionDialog] = useState<{ id: number; action: 'approve' | 'reject' } | null>(null);
  const [comments, setComments] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const { entities } = useAppSelector((state) => state.entities);

  const loadApprovals = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await approvalService.getPendingApprovals();
      setApprovals(data || []);
    } catch {
      setError('Failed to load pending approvals');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadApprovals(); }, []);

  const handleAction = async () => {
    if (!actionDialog) return;
    setSubmitting(true);
    try {
      if (actionDialog.action === 'approve') {
        await approvalService.approve(actionDialog.id, comments || undefined);
      } else {
        await approvalService.reject(actionDialog.id, comments || undefined);
      }
      setActionDialog(null);
      setComments('');
      loadApprovals();
    } catch {
      setError(`Failed to ${actionDialog.action} approval`);
    } finally {
      setSubmitting(false);
    }
  };

  const entityName = (entityId: number) => {
    const entity = entities.find((e) => e.id === entityId);
    return entity?.label || `Entity #${entityId}`;
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
        <Typography variant="h5">Pending Approvals</Typography>
        <Button startIcon={<RefreshIcon />} onClick={loadApprovals}>Refresh</Button>
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress /></Box>
      ) : (
        <Card>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>ID</TableCell>
                <TableCell>Entity</TableCell>
                <TableCell>Record ID</TableCell>
                <TableCell>Reason</TableCell>
                <TableCell>Status</TableCell>
                <TableCell>Requested</TableCell>
                <TableCell align="right">Actions</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {approvals.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7} align="center">
                    <Typography color="text.secondary" sx={{ py: 4 }}>
                      No pending approvals.
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                approvals.map((a) => (
                  <TableRow key={a.id} hover>
                    <TableCell>{a.id}</TableCell>
                    <TableCell>{entityName(a.entityId)}</TableCell>
                    <TableCell>{a.recordId}</TableCell>
                    <TableCell>{a.requestReason || '-'}</TableCell>
                    <TableCell>
                      <Chip label={a.approvalStatus} size="small"
                        color={STATUS_COLORS[a.approvalStatus] || 'default'} />
                    </TableCell>
                    <TableCell>{new Date(a.createdAt).toLocaleString()}</TableCell>
                    <TableCell align="right">
                      {a.approvalStatus === 'PENDING' && (
                        <>
                          <Button size="small" color="success" startIcon={<CheckCircleIcon />}
                            onClick={() => { setActionDialog({ id: a.id, action: 'approve' }); setComments(''); }}
                            sx={{ mr: 0.5 }}>
                            Approve
                          </Button>
                          <Button size="small" color="error" startIcon={<CancelIcon />}
                            onClick={() => { setActionDialog({ id: a.id, action: 'reject' }); setComments(''); }}>
                            Reject
                          </Button>
                        </>
                      )}
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </Card>
      )}

      {/* Approve/Reject Dialog */}
      <Dialog open={!!actionDialog} onClose={() => setActionDialog(null)} maxWidth="sm" fullWidth>
        <DialogTitle>
          {actionDialog?.action === 'approve' ? 'Approve Request' : 'Reject Request'}
        </DialogTitle>
        <DialogContent>
          <TextField
            label="Comments (optional)"
            value={comments}
            onChange={(e) => setComments(e.target.value)}
            fullWidth multiline minRows={3}
            sx={{ mt: 1 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setActionDialog(null)}>Cancel</Button>
          <Button variant="contained" onClick={handleAction} disabled={submitting}
            color={actionDialog?.action === 'approve' ? 'success' : 'error'}>
            {submitting ? 'Submitting...' : actionDialog?.action === 'approve' ? 'Approve' : 'Reject'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
